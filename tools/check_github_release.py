import urllib.request
import json
import sys

sys.stdout.reconfigure(encoding='utf-8')

url = "https://api.github.com/repos/ZDUONGZ/WuWa_VietHoa/releases/latest"
req = urllib.request.Request(url, headers={'User-Agent': 'Mozilla/5.0'})
try:
    with urllib.request.urlopen(req) as resp:
        data = json.loads(resp.read().decode())
        print("Release tag:", data.get("tag_name"))
        for a in data.get("assets", []):
            name = a["name"]
            size = a["size"]
            dl = a["browser_download_url"]
            print(f"  Asset: {name:30s} | Size: {size:10,d} bytes")
except Exception as e:
    print("Error:", e)
