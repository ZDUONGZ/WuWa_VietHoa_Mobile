import sqlite3
import sys
import re

sys.stdout.reconfigure(encoding='utf-8')

multi_path = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en\lang_multi_text.db"
flow_path = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en\lang_flow_text.db"
speaker_path = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en\lang_speaker.db"

print("--- 1. SPEAKER NAMES ---")
conn_spk = sqlite3.connect(speaker_path)
cur_spk = conn_spk.cursor()
tables_spk = [r[0] for r in cur_spk.execute("SELECT name FROM sqlite_master WHERE type='table';").fetchall()]
print("Speaker tables:", tables_spk)
for t in tables_spk:
    rows = cur_spk.execute(f"SELECT Id, Content FROM `{t}` LIMIT 10;").fetchall()
    for r in rows:
        print(f"  {r[0]}: {r[1]}")
conn_spk.close()

print("\n--- 2. FLOW TEXT SAMPLE ---")
conn_flow = sqlite3.connect(flow_path)
cur_flow = conn_flow.cursor()
tables_flow = [r[0] for r in cur_flow.execute("SELECT name FROM sqlite_master WHERE type='table';").fetchall()]
print("Flow tables:", tables_flow)
for t in tables_flow:
    rows = cur_flow.execute(f"SELECT Id, Content FROM `{t}` LIMIT 10;").fetchall()
    for r in rows:
        print(f"  {r[0]}: {r[1]}")
conn_flow.close()

print("\n--- 3. MULTI TEXT SAMPLES (QUEST & STORY DIALOGUES) ---")
conn_multi = sqlite3.connect(multi_path)
cur_multi = conn_multi.cursor()

# Check pronouns frequency in MultiText
pronouns = [
    ("tôi", r"\btôi\b"),
    ("bạn", r"\bbạn\b"),
    ("ngươi", r"\bngươi\b"),
    ("ta", r"\bta\b"),
    ("cậu", r"\bcậu\b"),
    ("tớ", r"\btớ\b"),
    ("mày", r"\bmày\b"),
    ("tao", r"\btao\b"),
    ("anh", r"\banh\b"),
    ("em", r"\bem\b"),
    ("ngài", r"\bngài\b"),
    ("hắn", r"\bhắn\b"),
    ("cô ấy", r"\bcô ấy\b"),
    ("anh ấy", r"\banh ấy\b"),
]

# Sample dialogues for analysis: Prologue / Chapter 1 / Main Quest
# Quest 118... or Quest 101... or Chapter 1
cur_multi.execute("SELECT Id, Content FROM MultiText WHERE Id LIKE 'Quest_%' AND length(Content) > 25 LIMIT 20;")
quest_samples = cur_multi.fetchall()
print("\nSample Quest Dialogues:")
for q in quest_samples[:10]:
    print(f"  [{q[0]}]: {q[1]}")

conn_multi.close()
