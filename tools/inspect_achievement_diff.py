import sqlite3
import sys

sys.stdout.reconfigure(encoding='utf-8')

p1 = r'd:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en\lang_achievement.db'
p2 = r'd:\Dự án Việt Hóa WuWa\old_mod_extracted\Client\Content\Aki\ConfigDB\en\lang_achievement.db'

c1 = sqlite3.connect(p1).cursor()
c2 = sqlite3.connect(p2).cursor()

c1.execute('SELECT COUNT(*) FROM Achievement')
cnt1 = c1.fetchone()[0]
c2.execute('SELECT COUNT(*) FROM Achievement')
cnt2 = c2.fetchone()[0]

print(f'lang_achievement.db: latest_en={cnt1}, old_mod={cnt2}')

# Find rows in c1 that differ from c2
c1.execute('SELECT Id, Content FROM Achievement')
d1 = dict(c1.fetchall())
c2.execute('SELECT Id, Content FROM Achievement')
d2 = dict(c2.fetchall())

diffs = 0
for k, v in d1.items():
    if k not in d2:
        print(f'New row in latest_en #{k}: {v}')
        diffs += 1
    elif d2[k] != v:
        print(f'Changed row #{k}:\n  OLD: {d2[k]}\n  NEW: {v}')
        diffs += 1
    if diffs >= 5: break
