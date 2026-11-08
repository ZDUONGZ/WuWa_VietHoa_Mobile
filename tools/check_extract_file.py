import sys
sys.stdout.reconfigure(encoding='utf-8')

with open(r"C:\Users\ADMIN\AppData\Local\Programs\Python\Python312\Lib\site-packages\pyuepak\entry.py", "r", encoding="utf-8") as f:
    lines = f.readlines()
    for i, line in enumerate(lines):
        if "def extract_file" in line or "def read_file" in line:
            print(f"Found at line {i}:")
            for j in range(i, min(i+50, len(lines))):
                print(f"  {lines[j]}", end="")
            print()
