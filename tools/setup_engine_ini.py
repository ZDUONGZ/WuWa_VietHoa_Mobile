import subprocess
import os

# 1. Pull existing Engine.ini
remote_ini = "/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Saved/Config/Android/Engine.ini"
local_ini = "tools/Engine.ini"

subprocess.run(["adb", "pull", remote_ini, local_ini], check=True)

with open(local_ini, "r", encoding="utf-8", errors="ignore") as f:
    content = f.read()

section = "[/Script/Engine.UserInterfaceSettings]"
scale_line = "ApplicationScale=1.100000"

if section in content:
    lines = content.splitlines()
    new_lines = []
    in_section = False
    scale_set = False
    for line in lines:
        if line.strip().startswith("[") and line.strip().endswith("]"):
            if in_section and not scale_set:
                new_lines.append(scale_line)
                scale_set = True
            in_section = (line.strip() == section)
        elif in_section and line.strip().startswith("ApplicationScale="):
            line = scale_line
            scale_set = True
        new_lines.append(line)
    if in_section and not scale_set:
        new_lines.append(scale_line)
    content = "\n".join(new_lines) + "\n"
else:
    content = content.rstrip() + f"\n\n{section}\n{scale_line}\n"

with open(local_ini, "w", encoding="utf-8") as f:
    f.write(content)

# 2. Push updated Engine.ini
subprocess.run(["adb", "push", local_ini, remote_ini], check=True)
subprocess.run(["adb", "shell", f"chmod 664 '{remote_ini}'"], check=True)
print("✅ Đã cập nhật Engine.ini với ApplicationScale=1.100000")
