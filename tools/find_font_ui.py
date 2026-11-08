import sys
sys.stdout.reconfigure(encoding='utf-8')
with open(r'd:\Dự án Việt Hóa WuWa\app\src\main\java\com\wuwa\viethoa\ui\HomeScreen.kt', 'r', encoding='utf-8') as f:
    lines = f.readlines()
for i, line in enumerate(lines):
    if 'FontOption.' in line:
        print(f"--- Around line {i+1} ---")
        for j in range(max(0, i-5), min(len(lines), i+35)):
            print(f"{j+1}: {lines[j]}", end='')
        print("\n")
