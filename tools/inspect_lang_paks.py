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

paks = [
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
    cmd = f'adb shell "tail -c 204 {base_remote}{p}"'
    res = subprocess.run(cmd, shell=True, capture_output=True)
    footer = res.stdout
    if len(footer) == 204:
        magic, ver, idx_off, idx_sz = struct.unpack("<IIQQ", footer[:24])
        if magic == 0x5a6f12e1:
            # Let's read first 256 bytes of index
            # Read index using dd
            skip = idx_off
            count = min(idx_sz, 1024)
            dd_cmd = f'adb shell "dd if={base_remote}{p} bs=1 skip={skip} count={count} 2>/dev/null"'
            raw_enc = subprocess.run(dd_cmd, shell=True, capture_output=True).stdout
            if len(raw_enc) >= 16:
                dec = decrypt_aes(raw_enc[:(len(raw_enc)//16)*16], AES_KEY)
                r = io.BytesIO(dec)
                try:
                    mlen = struct.unpack("<i", r.read(4))[0]
                    mount = r.read(abs(mlen)).decode("utf-8", errors="ignore").rstrip("\x00")
                    print(f"📦 {p}: Mount='{mount}'")
                except Exception as e:
                    print(f"📦 {p}: error {e}")
            else:
                print(f"📦 {p}: Valid pak, but index read failed")
        else:
            print(f"❌ {p}: Invalid magic")
    else:
        print(f"❌ {p}: Len = {len(footer)}")
