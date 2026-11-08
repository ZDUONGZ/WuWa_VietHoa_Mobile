import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

target_dir = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en"

print("==================================================")
print("1. CUTSCENE SUBTITLES (lang_subtitle_text.db)")
print("==================================================")
sub_p = target_dir + r"\lang_subtitle_text.db"
conn_sub = sqlite3.connect(sub_p)
rows_sub = conn_sub.execute("SELECT Id, Content FROM SubtitleText WHERE length(Content) > 20 LIMIT 25;").fetchall()
for sid, text in rows_sub:
    print(f"[{sid}]: {text}")
conn_sub.close()

print("\n==================================================")
print("2. FAVOR DIALOGUES (lang_favor.db -> FavorWord)")
print("==================================================")
fav_p = target_dir + r"\lang_favor.db"
conn_fav = sqlite3.connect(fav_p)
cur_fav = conn_fav.cursor()
tables_fav = [r[0] for r in cur_fav.execute("SELECT name FROM sqlite_master WHERE type='table';").fetchall()]
print("Favor tables:", tables_fav)
for t in tables_fav:
    cur_fav.execute(f"PRAGMA table_info(`{t}`);")
    cols = [c[1] for c in cur_fav.fetchall()]
    if "Content" in cols:
        print(f"\n--- Table: {t} ---")
        rows = cur_fav.execute(f"SELECT Id, Content FROM `{t}` WHERE length(Content) > 25 LIMIT 10;").fetchall()
        for rid, text in rows:
            print(f"  [{rid}]: {text}")
conn_fav.close()
