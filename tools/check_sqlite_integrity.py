import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

def check(name, path):
    print("Checking:", name)
    conn = sqlite3.connect(path)
    cur = conn.cursor()
    try:
        cur.execute("PRAGMA integrity_check;")
        print("  Integrity:", cur.fetchall())
        cur.execute("SELECT name, sql FROM sqlite_master WHERE type='table';")
        print("  Tables:", cur.fetchall())
    except Exception as e:
        print("  Error:", e)
    conn.close()

check("OLD", r"d:\Dự án Việt Hóa WuWa\old_mod_extracted\Client\Content\Aki\ConfigDB\en\lang_role.db")
check("NEW", r"d:\Dự án Việt Hóa WuWa\latest_en_extracted\Client\Content\Aki\ConfigDB\en\lang_role.db")
