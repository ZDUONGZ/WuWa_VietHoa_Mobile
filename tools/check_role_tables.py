import sqlite3

conn = sqlite3.connect(r'd:\Dự án Việt Hóa WuWa\latest_en_extracted\Client\Content\Aki\ConfigDB\en\lang_role.db')
cur = conn.cursor()
cur.execute("SELECT name, sql FROM sqlite_master WHERE type='table';")
tables = cur.fetchall()
print("Tables in latest lang_role.db:")
for t in tables:
    print(" ", t[0], "->", t[1])
    cur.execute(f"SELECT * FROM `{t[0]}` LIMIT 5;")
    for row in cur.fetchall():
        print("    Row:", row)
conn.close()
