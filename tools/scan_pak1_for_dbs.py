import subprocess
import struct
import io
import sys
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.backends import default_backend

sys.stdout.reconfigure(encoding='utf-8')

AES_KEY = bytes.fromhex('6F80948821CA338739A24D4D9F778BCAC0996B2EF2A73897A789C68AFF05174E')

def decrypt_aes(data, key):
    cipher = Cipher(algorithms.AES(key), modes.ECB(), backend=default_backend())
    decryptor = cipher.decryptor()
    return decryptor.update(data) + decryptor.finalize()

# Check pakchunk1 on phone
remote_path = "/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Content/Paks/pakchunk1-Android_ASTC.pak"
cmd = f'adb shell "stat -c %s \\"{remote_path}\\""'
res = subprocess.run(cmd, shell=True, capture_output=True, text=True)
size = int(res.stdout.strip())

skip = size - 204
cmd = f'adb shell "dd if=\\"{remote_path}\\" bs=1 skip={skip} count=204 2>/dev/null"'
raw_footer = subprocess.run(cmd, shell=True, capture_output=True).stdout[-204:]
magic, ver, idx_off, idx_sz = struct.unpack("<IIQQ", raw_footer[:24])
print("Magic:", hex(magic), "Ver:", ver, "IdxOff:", idx_off, "IdxSz:", idx_sz)

cmd = f'adb shell "dd if=\\"{remote_path}\\" bs=1 skip={idx_off} count={idx_sz} 2>/dev/null"'
idx_bytes = subprocess.run(cmd, shell=True, capture_output=True).stdout
if len(idx_bytes) % 16 == 0:
    try: idx_bytes = decrypt_aes(idx_bytes, AES_KEY)
    except: pass

r = io.BytesIO(idx_bytes)
mlen = struct.unpack("<i", r.read(4))[0]
mount = r.read(abs(mlen)).decode("utf-8", errors="ignore").rstrip("\x00")
count = struct.unpack("<I", r.read(4))[0]
r.read(8)
if struct.unpack("<I", r.read(4))[0]: r.seek(16 + 20, io.SEEK_CUR)
if struct.unpack("<I", r.read(4))[0]:
    doff, dsz = struct.unpack("<QQ", r.read(16))
    cmd = f'adb shell "dd if=\\"{remote_path}\\" bs=1 skip={doff} count={dsz} 2>/dev/null"'
    dir_bytes = subprocess.run(cmd, shell=True, capture_output=True).stdout
    if len(dir_bytes) % 16 == 0:
        try: dir_bytes = decrypt_aes(dir_bytes, AES_KEY)
        except: pass
    dr = io.BytesIO(dir_bytes)
    dir_count = struct.unpack("<I", dr.read(4))[0]
    print(f"Mount: {mount}, files: {count}")
    missing = {'lang_speaker.db', 'lang_multi_text_1sthalf.db', 'lang_common_param.db', 'lang_hot_patch.db', 'lang_flow_text.db', 'lang_subtitle_text.db', 'lang_occupation.db', 'lang_monsterDisplay.db', 'lang_custom_sequence.db', 'lang_multi_text.db'}
    for _ in range(dir_count):
        dlen = struct.unpack("<i", dr.read(4))[0]
        dname = dr.read(abs(dlen)).decode("utf-8", errors="ignore").rstrip("\x00")
        fcount = struct.unpack("<I", dr.read(4))[0]
        for _ in range(fcount):
            flen = struct.unpack("<i", dr.read(4))[0]
            fname = dr.read(abs(flen)).decode("utf-8", errors="ignore").rstrip("\x00")
            dr.seek(4, io.SEEK_CUR)
            for m in missing:
                if m.lower() in fname.lower():
                    print(f"Found {m}: {mount}{dname}{fname}")
