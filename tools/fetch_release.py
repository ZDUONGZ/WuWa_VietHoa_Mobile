import urllib.request
import json
import sys

sys.stdout.reconfigure(encoding='utf-8')

url = 'https://api.github.com/repos/ZDUONGZ/WuWa_VietHoa/releases/latest'
req = urllib.request.Request(url, headers={'User-Agent': 'Mozilla/5.0'})
try:
    with urllib.request.urlopen(req) as response:
        data = json.loads(response.read().decode())
        print('Tag:', data.get('tag_name'))
        for a in data.get('assets', []):
            print(f"Asset: {a['name']}, size={a['size']}")
except Exception as e:
    print('Error:', e)
