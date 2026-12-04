import subprocess
import sys

sys.stdout.reconfigure(encoding='utf-8')

res = subprocess.run(["adb", "logcat", "-d"], capture_output=True, text=True, errors="ignore")
lines = [l for l in res.stdout.splitlines() if "29771" in l]

print(f"Total lines for WuWa (29771): {len(lines)}")

# Look for errors, warnings, pak, sqlite, or undefined
interesting = []
for l in lines:
    low = l.lower()
    if any(k in low for k in ["error", "fail", "warn", "pak", "sqlite", "undefined", "aki", "config", "text", "db", "mount"]):
        interesting.append(l)

print(f"Interesting lines: {len(interesting)}")
with open("tools/wuwa_logcat.txt", "w", encoding="utf-8") as f:
    for l in interesting:
        f.write(l + "\n")

print("\n--- First 30 interesting lines ---")
for l in interesting[:30]:
    print(l)

print("\n--- Last 30 interesting lines ---")
for l in interesting[-30:]:
    print(l)
