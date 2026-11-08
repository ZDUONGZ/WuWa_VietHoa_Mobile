import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')
con = sqlite3.connect(r'd:\Dự án Việt Hóa WuWa\tools\wahu\App-Dich-WuWa-v3.0.16\project.db')
cur = con.cursor()

# Run checkpoint to merge WAL into DB
cur.execute("PRAGMA wal_checkpoint(FULL)")

tables = [r[0] for r in cur.execute("SELECT name FROM sqlite_master WHERE type='table'")]
for t in tables:
    count = cur.execute(f'SELECT count(*) FROM "{t}"').fetchone()[0]
    print(f"{t}: {count}")
    if count > 0 and count <= 5:
        print("  Sample:", cur.execute(f'SELECT * FROM "{t}" LIMIT 2').fetchall())
