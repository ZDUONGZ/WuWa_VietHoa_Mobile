import subprocess
import struct
import io
import sys
from pyuepak.oodle import oodle
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.backends import default_backend

sys.stdout.reconfigure(encoding='utf-8')

AES_KEY = bytes.fromhex('6F80948821CA338739A24D4D9F778BCAC0996B2EF2A73897A789C68AFF05174E')

def decrypt_aes(data, key):
    c = Cipher(algorithms.AES(key), modes.ECB(), backend=default_backend())
    d = c.decryptor()
    return d.update(data) + d.finalize()

remote_path = "/sdcard/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Saved/Resources/3.7.0/Resource/Base/pakchunk101-Android_ASTC.pak"
footer = subprocess.run(['adb', 'exec-out', 'tail', '-c', '204', remote_path], capture_output=True).stdout
magic, ver, idx_off, idx_sz = struct.unpack("<IIQQ", footer[:24])
print(f"idx_off: {idx_off}, idx_sz: {idx_sz}")

cmd_idx = ['adb', 'exec-out', 'dd', f'if={remote_path}', 'bs=1', f'skip={idx_off}', f'count={idx_sz}', 'status=none']
raw_enc = subprocess.run(cmd_idx, capture_output=True).stdout

# In UE4, if index is compressed, does it have an uncompressed size?
# Let's see: In footer:
# offset 0..4: magic
# offset 4..8: version
# offset 8..16: idx_off
# offset 16..24: idx_sz
# offset 24..44: sha1
# offset 44..45: is_enc
# offset 45..61: encryption_guid (16 bytes)
# ...
print("Footer first 64 hex:", footer[:64].hex())
ood = oodle()
# Try decompressing raw_enc directly or after AES
for name, data in [("raw", raw_enc), ("aes", decrypt_aes(raw_enc, AES_KEY))]:
    for test_sz in [idx_sz * 2, idx_sz * 4, idx_sz * 10, 200000]:
        try:
            decomp = ood.decompress(data, test_sz)
            print(f"🎉 Success {name} decompress with test_sz={test_sz}: decomp_len={len(decomp)}")
            r = io.BytesIO(decomp)
            mlen = struct.unpack("<i", r.read(4))[0]
            print(f"Mount len: {mlen}")
            if 0 < abs(mlen) < 256:
                mount = r.read(abs(mlen)).decode("utf-8", errors="ignore").rstrip("\x00")
                ecnt = struct.unpack("<I", r.read(4))[0]
                print(f"Mount: '{mount}', count: {ecnt}")
                break
        except Exception as e:
            pass
