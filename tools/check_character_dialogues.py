import sqlite3
import sys
import re

sys.stdout.reconfigure(encoding='utf-8')

multi_path = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en\lang_multi_text.db"
sub_path = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en\lang_subtitle_text.db"

conn = sqlite3.connect(multi_path)
cur = conn.cursor()

def search_character_dialogues(name, keywords, limit=5):
    print(f"\n==================================================")
    print(f"🔍 DIALOGUES RELATED TO: {name}")
    print(f"==================================================")
    # Search in MultiText
    query = f"""
        SELECT Id, Content FROM MultiText 
        WHERE (Content LIKE '%{name}%' OR Id LIKE '%{name}%')
          AND length(Content) > 20
          AND (Content LIKE '%tôi%' OR Content LIKE '%cậu%' OR Content LIKE '%ngươi%' OR Content LIKE '%ta%' OR Content LIKE '%mình%' OR Content LIKE '%anh%' OR Content LIKE '%em%')
        LIMIT {limit};
    """
    rows = cur.execute(query).fetchall()
    for rid, text in rows:
        print(f"\n[{rid}]:")
        for line in text.splitlines():
            if line.strip():
                print(f"  {line.strip()}")

characters = [
    ("Yangyang", "Yangyang"),
    ("Chixia", "Chixia"),
    ("Jiyan", "Jiyan"),
    ("Jinshi", "Jin'xi"),
    ("Scar", "Scar"),
    ("Baizhi", "Baizhi"),
    ("Changli", "Changli"),
    ("Shorekeeper", "Shorekeeper"),
]

for char_name, kw in characters:
    search_character_dialogues(char_name, kw, limit=4)

conn.close()

# Also inspect SubtitleText cutscenes where character names often appear
print("\n==================================================")
print("🔍 CUTSCENE SUBTITLES - DIALOGUES WITH CHARACTER NAMES")
print("==================================================")
conn_sub = sqlite3.connect(sub_path)
sub_rows = conn_sub.execute("""
    SELECT Id, Content FROM SubtitleText 
    WHERE length(Content) > 25
      AND (Content LIKE '%Rover%' OR Content LIKE '%Yangyang%' OR Content LIKE '%Chixia%' OR Content LIKE '%Jiyan%' OR Content LIKE '%Scar%')
    LIMIT 10;
""").fetchall()
for sid, text in sub_rows:
    print(f"\n[Sub #{sid}]: {text}")
conn_sub.close()
