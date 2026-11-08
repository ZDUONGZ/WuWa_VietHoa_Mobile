import sqlite3
import re
import sys
from collections import defaultdict, Counter

sys.stdout.reconfigure(encoding='utf-8')

multi_path = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en\lang_multi_text.db"
sub_path = r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en\lang_subtitle_text.db"

conn = sqlite3.connect(multi_path)
cur = conn.cursor()

# 1. Pronoun frequency in MultiText
pronoun_patterns = {
    "cậu - tớ/mình": [r"\bcậu\b", r"\btớ\b", r"\bmình\b"],
    "tôi - bạn": [r"\btôi\b", r"\bbạn\b"],
    "ngươi - ta": [r"\bngươi\b", r"\bta\b"],
    "huynh - đệ / muội": [r"\bhuynh\b", r"\bđệ\b", r"\bmuội\b", r"\btỷ\b"],
    "anh - em": [r"\banh\b", r"\bem\b"],
    "ngài": [r"\bngài\b"],
    "tiểu thư / công tử": [r"\btiểu thư\b", r"\bcông tử\b"],
    "hắn / gã / ả": [r"\bhắn\b", r"\bgã\b", r"\bả\b"]
}

counts = Counter()
cur.execute("SELECT Content FROM MultiText WHERE length(Content) > 10;")
total_rows = 0

sample_ban = []
sample_nguoi = []
sample_cau = []
sample_ngai = []
sample_inconsistent = []

while True:
    batch = cur.fetchmany(10000)
    if not batch: break
    for (text,) in batch:
        total_rows += 1
        for cat, pats in pronoun_patterns.items():
            for p in pats:
                if re.search(p, text, re.IGNORECASE):
                    counts[p] += 1

        # Check for awkward machine translation "Bạn" in dialogues
        if re.search(r"\bBạn\b", text) and ("?" in text or "!" in text) and len(sample_ban) < 15:
            # check if it looks like system UI or actual NPC dialogue
            if not any(k in text for k in ["hệ thống", "thử thách", "thao tác", "nhấp", "kích hoạt", "giao diện", "cài đặt", "thoát"]):
                sample_ban.append(text)

        # Check "ngươi" dialogues
        if re.search(r"\bngươi\b", text, re.IGNORECASE) and len(sample_nguoi) < 10:
            sample_nguoi.append(text)

        # Check "cậu - mình" dialogues
        if re.search(r"\bcậu\b", text, re.IGNORECASE) and re.search(r"\bmình\b", text, re.IGNORECASE) and len(sample_cau) < 10:
            sample_cau.append(text)

        # Check "ngài" dialogues
        if re.search(r"\bngài\b", text, re.IGNORECASE) and len(sample_ngai) < 10:
            sample_ngai.append(text)

print(f"Total rows scanned: {total_rows:,}")
print("\nPronoun word frequency:")
for p, c in counts.most_common():
    print(f"  {p:15s}: {c:,} occurrences")

print("\n--- A. SAMPLES OF 'BẠN' IN CONVERSATIONS (Check if MT artifact) ---")
for s in sample_ban[:8]:
    print(f"  * {s.strip()[:120]}")

print("\n--- B. SAMPLES OF 'NGƯƠI - TA' (Ancient / Antagonist / Solemn tone) ---")
for s in sample_nguoi[:6]:
    print(f"  * {s.strip()[:120]}")

print("\n--- C. SAMPLES OF 'CẬU - MÌNH / TỚ' (Friendly peer tone) ---")
for s in sample_cau[:6]:
    print(f"  * {s.strip()[:120]}")

print("\n--- D. SAMPLES OF 'NGÀI' (Respectful / Subordinate tone) ---")
for s in sample_ngai[:6]:
    print(f"  * {s.strip()[:120]}")

conn.close()
