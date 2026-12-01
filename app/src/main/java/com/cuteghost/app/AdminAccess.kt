package com.cuteghost.app

import android.content.Context
import java.security.MessageDigest
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Sign-in for the ADMIN panel (developer tools: hatch eggs, add stars, unlock everything...).
 * Only a salted PBKDF2 hash of "email:password" is stored here, never the password itself.
 * This is a convenience lock for a local game (no server, no personal data), not strong security:
 * anyone with enough skill can extract the app and bypass it.
 * After 5 wrong attempts the sign-in is blocked for 5 minutes.
 */
object AdminAccess {
    private const val PREFS = "ghost_admin"
    private const val MAX_FAILS = 5
    private const val LOCK_MS = 5L * 60L * 1000L
    private const val ITERATIONS = 100000
    private const val SALT_HEX = "27f06fbe56a2b662a3e3d514e8a8ee97"
    private const val HASH_HEX = "1f642d8d0f458ff2e4fd1bc8d51e52192af9c2aff4417e6a440763dee185c4e1"

    /** Milliseconds left before another attempt is allowed (0 = allowed now). */
    fun lockedMs(context: Context): Long {
        val until = prefs(context).getLong("lock_until", 0L)
        return (until - System.currentTimeMillis()).coerceAtLeast(0L)
    }

    /** Checks the credentials. Slow on purpose (PBKDF2): call it off the main thread. */
    fun verify(context: Context, email: String, password: String): Boolean {
        if (lockedMs(context) > 0L) return false
        val ok = try {
            val spec = PBEKeySpec(
                (email.trim().lowercase() + ":" + password).toCharArray(),
                hex(SALT_HEX), ITERATIONS, 256
            )
            val derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
            MessageDigest.isEqual(derived, hex(HASH_HEX))
        } catch (e: Exception) {
            false
        }
        val p = prefs(context)
        if (ok) {
            p.edit().putInt("fails", 0).putLong("lock_until", 0L).apply()
        } else {
            val fails = p.getInt("fails", 0) + 1
            if (fails >= MAX_FAILS) {
                p.edit().putInt("fails", 0).putLong("lock_until", System.currentTimeMillis() + LOCK_MS).apply()
            } else {
                p.edit().putInt("fails", fails).apply()
            }
        }
        return ok
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun hex(s: String): ByteArray =
        ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
}
