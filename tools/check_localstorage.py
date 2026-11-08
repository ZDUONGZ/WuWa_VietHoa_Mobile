import subprocess
import sqlite3
import tempfile
import os
import sys

sys.stdout.reconfigure(encoding='utf-8')

cmd = ['adb', 'exec-out', 'cat', '/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Saved/LocalStorage/LocalStorage.db']
raw = subprocess.run(cmd, capture_output=True).stdout

with tempfile.NamedTemporaryFile(suffix='.db', delete=False) as tf:
    tf.write(raw)
    tname = tf.name

conn = sqlite3.connect(tname)
cur = conn.cursor()
tables = [r[0] for r in cur.execute("SELECT name FROM sqlite_master WHERE type='table';").fetchall()]
print('LocalStorage tables:', tables)
for t in tables:
    rows = cur.execute(f"SELECT * FROM `{t}`;").fetchall()
    print(f"Total rows in {t}: {len(rows)}")
    for r in rows:
        r_str = str(r)
        if any(k in r_str.lower() for k in ['lang', 'en', 'zh', 'vi', 'text', 'voice', 'audio', 'select']):
            print("  Match:", r)

conn.close()
os.remove(tname)
