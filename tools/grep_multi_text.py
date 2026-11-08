import subprocess
import os

paks = [
    "pakchunk1-Android_ASTC.pak",
    "pakchunk2-Android_ASTC.pak",
    "pakchunk5-Android_ASTC.pak",
    "pakchunk8-Android_ASTC.pak",
    "pakchunk18-Android_ASTC.pak",
    "pakchunk31-Android_ASTC.pak",
    "pakchunk32-Android_ASTC.pak",
    "pakchunk33-Android_ASTC.pak",
    "pakchunk34-Android_ASTC.pak",
    "pakchunk35-Android_ASTC.pak",
    "pakchunk36-Android_ASTC.pak",
    "pakchunk40-Android_ASTC.pak",
    "pakchunk42-Android_ASTC.pak",
    "pakchunk101-Android_ASTC.pak",
    "pakchunk102-Android_ASTC.pak",
    "pakchunk103-Android_ASTC.pak",
    "pakchunk104-Android_ASTC.pak",
    "pakchunk105-Android_ASTC.pak",
    "pakchunk106-Android_ASTC.pak",
    "pakchunk107-Android_ASTC.pak",
    "pakchunk109-Android_ASTC.pak",
    "pakchunk110-Android_ASTC.pak",
    "pakchunk111-Android_ASTC.pak",
    "pakchunk112-Android_ASTC.pak",
    "pakchunk113-Android_ASTC.pak",
]

base_remote = "/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Saved/Resources/3.7.0/Resource/Base/"

for p in paks:
    cmd = f'adb shell "grep -F -m 1 lang_multi_text {base_remote}{p} 2>/dev/null"'
    res = subprocess.run(cmd, shell=True, capture_output=True)
    if res.stdout:
        print(f"🔥 FOUND in {p}!")
    else:
        # Also check Content/Paks/
        pass
print("Done scan.")
