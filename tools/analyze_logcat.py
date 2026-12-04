import subprocess
import sys

sys.stdout.reconfigure(encoding='utf-8')

res = subprocess.run(["adb", "logcat", "-d"], capture_output=True, text=True, errors="ignore")
lines = res.stdout.splitlines()

keywords = ["pak", "mount", "configdb", "sqlite", "undefined", "aki", "kuro", "lang_"]
matches = []

for line in lines:
    low = line.lower()
    if any(k in low for k in keywords):
        matches.append(line)

print(f"Total logcat lines: {len(lines)}")
print(f"Matched lines: {len(matches)}")

print("\n--- Recent 50 matches ---")
for m in matches[-50:]:
    print(m)
