import subprocess
import struct
import io
import sys
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.backends import default_backend

sys.stdout.reconfigure(encoding='utf-8')

AES_KEY = bytes.fromhex('6F80948821CA338739A24D4D9F778BCAC0996B2EF2A73897A789C68AFF05174E')

def decrypt_aes(data, key):
    c = Cipher(algorithms.AES(key), modes.ECB(), backend=default_backend())
    d = c.decryptor()
    return d.update(data) + d.finalize()

pak_remote = "/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Content/Paks/pakchunk1-Android_ASTC.pak"

cmd_footer = ['adb', 'exec-out', 'tail', '-c', '204', pak_remote]
footer = subprocess.run(cmd_footer, capture_output=True).stdout
print(f"Footer len: {len(footer)}")
magic, ver, idx_off, idx_sz = struct.unpack("<IIQQ", footer[:24])
print(f"Magic: {hex(magic)}, Ver: {ver}, idx_off: {idx_off}, idx_sz: {idx_sz}")

cmd_idx = ['adb', 'exec-out', 'dd', f'if={pak_remote}', 'bs=1', f'skip={idx_off}', f'count={idx_sz}', 'status=none']
raw_enc = subprocess.run(cmd_idx, capture_output=True).stdout
print(f"Read index bytes: {len(raw_enc)}")

# Check if encrypted or unencrypted
raw_idx = decrypt_aes(raw_enc, AES_KEY)
r = io.BytesIO(raw_idx)
mlen = struct.unpack("<i", r.read(4))[0]
print(f"Mount len: {mlen}")
if 0 < abs(mlen) < 256:
    mount = r.read(abs(mlen)).decode("utf-8", errors="ignore").rstrip("\x00")
    print(f"Mount point: {mount}")
    ecnt = struct.unpack("<I", r.read(4))[0]
    print(f"Entries count: {ecnt}")
else:
    # try unencrypted
    r2 = io.BytesIO(raw_enc)
    mlen2 = struct.unpack("<i", r2.read(4))[0]
    print(f"Unencrypted Mount len: {mlen2}")
    if 0 < abs(mlen2) < 256:
        mount2 = r2.read(abs(mlen2)).decode("utf-8", errors="ignore").rstrip("\x00")
        print(f"Unencrypted Mount: {mount2}")
