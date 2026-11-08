import re
import sys

sys.stdout.reconfigure(encoding='utf-8')

with open(r"d:\Dự án Việt Hóa WuWa\tools\wahu\App-Dich-WuWa-v3.0.16\WAHU Community.exe", "rb") as f:
    data = f.read()

# find strings matching font or .pak
matches = set(re.findall(rb"[a-zA-Z0-9_\-/\.]{4,}\.(?:pak|ttf|otf|uasset)", data, re.IGNORECASE))
for m in sorted(matches):
    print(m.decode('utf-8', errors='ignore'))

print("\n--- URLs ---")
urls = set(re.findall(rb"https?://[a-zA-Z0-9_\-\./]+", data))
for u in sorted(urls):
    u_str = u.decode('utf-8', errors='ignore')
    if "github" in u_str or "font" in u_str or "wahu" in u_str:
        print(u_str)
