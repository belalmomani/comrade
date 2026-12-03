# Cuts the counting recording (one voice saying 1 to 10) into the ten clips used by the game (res/raw/num_1.wav ...).
# If a clip starts or ends in the wrong place, change its (start, end) seconds below and run:
#   python3 tools/split_numbers.py heygen-speech.mp3
# (needs ffmpeg and numpy)
import sys, subprocess, wave
import numpy as np
CUTS = [(0.30, 0.76), (1.02, 1.56), (1.86, 2.34), (2.56, 3.04), (3.28, 3.74),
        (3.90, 4.40), (4.60, 5.12), (5.32, 5.90), (6.08, 6.50), (6.66, 7.08)]
src = sys.argv[1]
subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', src, '-ac', '1', '-ar', '22050', '/tmp/full.wav'], check=True)
w = wave.open('/tmp/full.wav'); R = w.getframerate()
x = np.frombuffer(w.readframes(w.getnframes()), dtype=np.int16).astype(float) / 32768
for n, (a, b) in enumerate(CUTS, 1):
    y = x[int((a - 0.05) * R):int((b + 0.07) * R)].copy()
    f = int(0.012 * R); y[:f] *= np.linspace(0, 1, f)
    g = int(0.04 * R); y[-g:] *= np.linspace(1, 0, g)
    y = y / np.abs(y).max() * 0.9
    o = wave.open('app/src/main/res/raw/num_%d.wav' % n, 'wb')
    o.setnchannels(1); o.setsampwidth(2); o.setframerate(R)
    o.writeframes((y * 32767).astype(np.int16).tobytes()); o.close()
print('done')
