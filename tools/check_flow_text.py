import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

for path in [
    'clean_en_backup/Client/Content/Aki/ConfigDB/en/lang_flow_text.db',
    'latest_en/Client/Content/Aki/ConfigDB/en/lang_flow_text.db',
    'old_mod_extracted_hanviet/Client/Content/Aki/ConfigDB/en/lang_flow_text.db'
]:
    conn = sqlite3.connect(path)
    c = conn.cursor()
    c.execute("SELECT name FROM sqlite_master WHERE type='table'")
    print(path, c.fetchall())
