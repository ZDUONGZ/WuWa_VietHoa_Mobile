import subprocess
import struct
import io

pak_path = '/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Saved/Resources/3.7.0/Resource/Base/pakchunk2-Android_ASTC.pak'
cmd = f"adb exec-out \"tail -c 204 '{pak_path}'\""
footer = subprocess.run(cmd, shell=True, capture_output=True).stdout[-204:]
magic, ver, idx_off, idx_sz = struct.unpack('<IIQQ', footer[:24])
enc = footer[44] != 0

cmd_idx = f"adb exec-out \"dd if='{pak_path}' bs=1 skip={idx_off} count={idx_sz} status=none\""
raw_idx = subprocess.run(cmd_idx, shell=True, capture_output=True).stdout
print(f"raw_idx: {len(raw_idx)} bytes, hex: {raw_idx[:64].hex()}")

r = io.BytesIO(raw_idx)
mlen = struct.unpack('<i', r.read(4))[0]
mount = r.read(abs(mlen)).decode('utf-8', errors='ignore').rstrip('\x00')
entry_count = struct.unpack('<I', r.read(4))[0]
seed = struct.unpack('<Q', r.read(8))[0]
print(f"Mount: {mount}, entry_count: {entry_count}, seed: {hex(seed)}")
