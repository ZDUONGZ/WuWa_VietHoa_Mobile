import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

sub_path = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en\lang_subtitle_text.db"
conn = sqlite3.connect(sub_path)
rows = conn.execute("SELECT Id, Content FROM SubtitleText WHERE Id BETWEEN 450 AND 530;").fetchall()
print(f"Prologue / First meeting subtitles ({len(rows)} lines):")
for rid, text in rows:
    print(f"  [{rid}]: {text}")
conn.close()
