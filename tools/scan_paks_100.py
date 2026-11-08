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

# Let's inspect pakchunk101 to 113 on the phone
pak_nums = [101, 102, 103, 104, 105, 106, 107, 109, 110, 111, 112, 113]

for num in pak_nums:
    remote_path = f"/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Saved/Resources/3.7.0/Resource/Base/pakchunk{num}-Android_ASTC.pak"
    # read last 204 bytes
    footer = subprocess.run(['adb', 'exec-out', 'tail', '-c', '204', remote_path], capture_output=True).stdout
    if len(footer) < 204: continue
    magic, ver, idx_off, idx_sz = struct.unpack("<IIQQ", footer[:24])
    if magic != 0x5a6f12e1: continue

    # read index
    cmd_idx = ['adb', 'exec-out', 'dd', f'if={remote_path}', 'bs=1', f'skip={idx_off}', f'count={idx_sz}', 'status=none']
    raw_enc = subprocess.run(cmd_idx, capture_output=True).stdout
    
    # Try decrypt AES
    try:
        raw_dec = decrypt_aes(raw_enc, AES_KEY)
    except Exception:
        raw_dec = raw_enc

    # Check mount point
    r = io.BytesIO(raw_dec)
    mlen = struct.unpack("<i", r.read(4))[0]
    if 0 < abs(mlen) < 256:
        mount = r.read(abs(mlen)).decode("utf-8", errors="ignore").rstrip("\x00")
        ecnt = struct.unpack("<I", r.read(4))[0]
        print(f"📦 pakchunk{num}: mount='{mount}', entries={ecnt}")
    else:
        # Check unencrypted
        r2 = io.BytesIO(raw_enc)
        mlen2 = struct.unpack("<i", r2.read(4))[0]
        if 0 < abs(mlen2) < 256:
            mount2 = r2.read(abs(mlen2)).decode("utf-8", errors="ignore").rstrip("\x00")
            ecnt2 = struct.unpack("<I", r2.read(4))[0]
            print(f"📦 pakchunk{num} (unenc): mount='{mount2}', entries={ecnt2}")
        else:
            print(f"📦 pakchunk{num}: mlen={mlen}, mlen2={mlen2}")
