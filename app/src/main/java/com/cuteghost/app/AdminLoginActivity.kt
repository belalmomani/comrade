package com.cuteghost.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

/** Sign-in screen for the admin panel. It is separate from the parents' panel. */
class AdminLoginActivity : Activity() {

    private lateinit var email: EditText
    private lateinit var password: EditText
    private lateinit var status: TextView
    private lateinit var login: Button

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER_HORIZONTAL
        col.layoutDirection = View.LAYOUT_DIRECTION_RTL
        col.setPadding(dp(28), dp(48), dp(28), dp(28))

        val title = TextView(this)
        title.text = "دخول الأدمن"
        title.textSize = 26f
        title.setTextColor(Color.parseColor("#2B2540"))
        title.gravity = Gravity.CENTER
        col.addView(title)

        val note = TextView(this)
        note.text = "لوحة الأدمن أدوات للمطوّر فقط، وهي منفصلة عن لوحة الأهل."
        note.textSize = 15f
        note.setTextColor(Color.parseColor("#5C5675"))
        note.gravity = Gravity.CENTER
        note.setPadding(0, dp(8), 0, dp(20))
        col.addView(note)

        email = EditText(this)
        email.hint = "البريد الإلكتروني"
        email.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        email.layoutDirection = View.LAYOUT_DIRECTION_LTR
        col.addView(email, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        password = EditText(this)
        password.hint = "كلمة المرور"
        password.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        password.layoutDirection = View.LAYOUT_DIRECTION_LTR
        col.addView(password, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        login = Button(this)
        login.text = "دخول"
        login.setOnClickListener { submit() }
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(20)
        col.addView(login, lp)

        status = TextView(this)
        status.textSize = 15f
        status.setTextColor(Color.parseColor("#B3261E"))
        status.gravity = Gravity.CENTER
        status.setPadding(0, dp(14), 0, 0)
        col.addView(status)

        val back = Button(this)
        back.text = "رجوع"
        back.setOnClickListener { finish() }
        val blp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        blp.topMargin = dp(24)
        col.addView(back, blp)

        setContentView(col)
        Edge.apply(this)
    }

    private fun submit() {
        val wait = AdminAccess.lockedMs(this)
        if (wait > 0L) {
            status.text = "محاولات كثيرة خاطئة. حاول بعد " + ((wait + 59_999L) / 60_000L) + " دقيقة."
            return
        }
        val e = email.text.toString()
        val p = password.text.toString()
        login.isEnabled = false
        status.text = ""
        Thread {
            val ok = AdminAccess.verify(applicationContext, e, p)
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                login.isEnabled = true
                if (ok) {
                    password.setText("")
                    val intent = Intent(this, MainActivity::class.java)
                    intent.putExtra(MainActivity.EXTRA_ADMIN, true)
                    startActivity(intent)
                    finish()
                } else {
                    status.text = if (AdminAccess.lockedMs(this) > 0L) {
                        "محاولات كثيرة خاطئة. انتظر 5 دقائق."
                    } else {
                        "البريد أو كلمة المرور غير صحيحة."
                    }
                }
            }
        }.start()
    }
}
