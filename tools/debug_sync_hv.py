import sqlite3
import os

hv_old_dir = r"d:\Dự án Việt Hóa WuWa\old_mod_extracted_hanviet\Client\Content\Aki\ConfigDB\en"
target_hv_dir = r"d:\Dự án Việt Hóa WuWa\latest_hanviet\Client\Content\Aki\ConfigDB\en"

p1 = os.path.join(hv_old_dir, 'lang_role.db')
p2 = os.path.join(target_hv_dir, 'lang_role.db')
print('p1 exists:', os.path.exists(p1))
print('p2 exists:', os.path.exists(p2))

try:
    c1 = sqlite3.connect(p1).cursor()
    c1.execute("SELECT name FROM sqlite_master WHERE type='table'")
    tables = c1.fetchall()
    print('Tables in p1:', tables)
    for t in tables:
        c1.execute(f"PRAGMA table_info(`{t[0]}`)")
        print(f"Table {t[0]} cols:", [c[1] for c in c1.fetchall()])
except Exception as e:
    print('c1 error:', e)

try:
    c2 = sqlite3.connect(p2).cursor()
    c2.execute("SELECT name FROM sqlite_master WHERE type='table'")
    tables2 = c2.fetchall()
    print('Tables in p2:', tables2)
    for t in tables2:
        c2.execute(f"PRAGMA table_info(`{t[0]}`)")
        print(f"Table {t[0]} cols:", [c[1] for c in c2.fetchall()])
except Exception as e:
    print('c2 error:', e)
