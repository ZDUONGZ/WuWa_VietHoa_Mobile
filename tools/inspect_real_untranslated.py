import json
import sys

sys.stdout.reconfigure(encoding='utf-8')

with open(r"d:\Dự án Việt Hóa WuWa\english_sentences_to_translate.json", "r", encoding="utf-8") as f:
    data = json.load(f)

dnt = [x for x in data if "dnt/" in x['en'].lower()]
real = [x for x in data if "dnt/" not in x['en'].lower()]

print(f"Tổng số câu: {len(data)}")
print(f"  - Câu đánh dấu 'dnt/' (Do Not Translate - lời bài hát/hệ thống): {len(dnt)}")
print(f"  - Câu thực sự cần dịch: {len(real)}")

print("\n--- Danh sách câu cần dịch ---")
for r in real:
    print(f"[{r['db']} -> {r['table']} #{r['id']}]:\n  EN: {r['en']}\n")
