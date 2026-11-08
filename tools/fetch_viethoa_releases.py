import urllib.request
import json
import sys

sys.stdout.reconfigure(encoding='utf-8')

url = 'https://api.github.com/repos/Viet-Hoa-WuWa/Viet-Hoa-WuWa/releases'
req = urllib.request.Request(url, headers={'User-Agent': 'Mozilla/5.0'})
try:
    with urllib.request.urlopen(req) as resp:
        data = json.loads(resp.read().decode())
        print('Total releases:', len(data))
        for r in data[:5]:
            print('Release:', r.get('tag_name'), r.get('name'))
            for a in r.get('assets', []):
                print(f"  Asset: {a['name']}, size={a['size']}, url={a['browser_download_url']}")
except Exception as e:
    print('Error:', e)
