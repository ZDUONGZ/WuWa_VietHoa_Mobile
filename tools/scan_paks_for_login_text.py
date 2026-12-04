import os
import subprocess
import sys

sys.stdout.reconfigure(encoding='utf-8')

extracted_dir = r"d:\Dự án Việt Hóa WuWa\extracted"

targets = [b"Tap to land in Solaris-3", b"Solaris-3", b"Bulletin", b"Login Status:"]

for fname in os.listdir(extracted_dir):
    p = os.path.join(extracted_dir, fname)
    if not os.path.isfile(p): continue
    size = os.path.getsize(p)
    print(f"Scanning {fname} ({size / 1024 / 1024:.1f} MB)...")
    with open(p, "rb") as f:
        data = f.read()
        for t in targets:
            pos = 0
            count = 0
            while True:
                idx = data.find(t, pos)
                if idx == -1: break
                count += 1
                pos = idx + len(t)
            if count > 0:
                print(f"  -> Found {count} occurrences of {t.decode()} in {fname}!")
