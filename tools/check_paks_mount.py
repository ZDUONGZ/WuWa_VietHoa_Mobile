import struct
import io
import subprocess
import sys
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.backends import default_backend

sys.stdout.reconfigure(encoding='utf-8')

AES_KEY = bytes.fromhex('6F80948821CA338739A24D4D9F778BCAC0996B2EF2A73897A789C68AFF05174E')
def decrypt_aes(data, key):
    c = Cipher(algorithms.AES(key), modes.ECB(), backend=default_backend())
    d = c.decryptor()
    return d.update(data) + d.finalize()

for pak in ['pakchunk0-Android_ASTC.pak', 'pakchunk1-Android_ASTC.pak']:
    path = '/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Content/Paks/' + pak
    ft = subprocess.run(['adb', 'exec-out', 'tail', '-c', '204', path], capture_output=True).stdout
    magic, ver, idx_off, idx_sz = struct.unpack('<IIQQ', ft[:24])
    raw = subprocess.run(['adb', 'exec-out', 'dd', f'if={path}', 'bs=1', f'skip={idx_off}', f'count={min(idx_sz, 1024)}', 'status=none'], capture_output=True).stdout
    try:
        dec = decrypt_aes(raw[:(len(raw)//16)*16], AES_KEY)
    except:
        dec = raw
    for buf in [dec, raw]:
        r = io.BytesIO(buf)
        try:
            mlen = struct.unpack('<i', r.read(4))[0]
            if 0 < abs(mlen) < 100:
                mount = r.read(abs(mlen)).decode('utf-8', errors='ignore').rstrip('\x00')
                print(f"{pak}: mount='{mount}'")
                break
        except:
            pass
