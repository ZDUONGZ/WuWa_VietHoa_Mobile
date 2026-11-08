import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

def check_db(path):
    conn = sqlite3.connect(path)
    cur = conn.cursor()
    cur.execute("SELECT name, sql FROM sqlite_master WHERE type='table';")
    tables = cur.fetchall()
    print("=" * 40)
    print("DB:", path)
    for t in tables:
        print("  Table:", t[0])
        print("  Schema:", t[1])
        cur.execute(f"SELECT * FROM `{t[0]}` LIMIT 5;")
        rows = cur.fetchall()
        for r in rows:
            print("    Row:", r)
    conn.close()

check_db(r"d:\Dự án Việt Hóa WuWa\old_mod_extracted\Client\Content\Aki\ConfigDB\en\lang_role.db")
check_db(r"d:\Dự án Việt Hóa WuWa\old_mod_extracted\Client\Content\Aki\ConfigDB\en\lang_quest.db")
check_db(r"d:\Dự án Việt Hóa WuWa\old_mod_extracted\Client\Content\Aki\ConfigDB\en\lang_multi_text.db")
