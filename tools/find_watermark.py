import subprocess
import sys

sys.stdout.reconfigure(encoding='utf-8')

# Search inside libUE4.so or APK on phone
cmd = ["adb", "shell", "grep -a '非正式文本' /data/app/~~*==/com.kurogame.wutheringwaves.global-*/lib/arm64/*.so 2>/dev/null"]
res = subprocess.run(cmd, capture_output=True, text=True, errors="ignore")
print("Grep so output:", res.stdout[:500])

cmd = ["adb", "shell", "strings /data/app/~~*==/com.kurogame.wutheringwaves.global-*/lib/arm64/libUE4.so 2>/dev/null | grep '非正式文本'"]
res = subprocess.run(cmd, capture_output=True, text=True, errors="ignore")
print("Strings libUE4.so:", res.stdout[:500])
