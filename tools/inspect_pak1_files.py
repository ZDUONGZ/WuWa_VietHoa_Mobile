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

idx_off = 251570797
idx_sz = 89424

cmd_idx = ['adb', 'exec-out', 'dd', f'if={pak_remote}', 'bs=1', f'skip={idx_off}', f'count={idx_sz}', 'status=none']
raw_enc = subprocess.run(cmd_idx, capture_output=True).stdout
raw_idx = decrypt_aes(raw_enc, AES_KEY)
r = io.BytesIO(raw_idx)
mlen = struct.unpack("<i", r.read(4))[0]
mount = r.read(abs(mlen)).decode("utf-8", errors="ignore").rstrip("\x00")
ecnt = struct.unpack("<I", r.read(4))[0]
seed = struct.unpack("<Q", r.read(8))[0]
has_path = struct.unpack("<I", r.read(4))[0]
if has_path: r.seek(16 + 20, io.SEEK_CUR)
has_dir = struct.unpack("<I", r.read(4))[0]
doff, dsz = struct.unpack("<QQ", r.read(16))
r.seek(20, io.SEEK_CUR)

print(f"Directory index at {doff}, size {dsz}")
cmd_dir = ['adb', 'exec-out', 'dd', f'if={pak_remote}', 'bs=1', f'skip={doff}', f'count={dsz}', 'status=none']
raw_dir_enc = subprocess.run(cmd_dir, capture_output=True).stdout
raw_dir = decrypt_aes(raw_dir_enc, AES_KEY)
dr = io.BytesIO(raw_dir)
dir_count = struct.unpack("<I", dr.read(4))[0]

all_files = []
for _ in range(dir_count):
    dlen = struct.unpack("<i", dr.read(4))[0]
    dname = dr.read(abs(dlen)).decode("utf-8", errors="ignore").rstrip("\x00").strip("/")
    if dname: dname += "/"
    fcount = struct.unpack("<I", dr.read(4))[0]
    for _ in range(fcount):
        flen = struct.unpack("<i", dr.read(4))[0]
        fname = dr.read(abs(flen)).decode("utf-8", errors="ignore").rstrip("\x00")
        enc_idx = struct.unpack("<i", dr.read(4))[0]
        all_files.append(dname + fname)

print(f"Total files in pakchunk1: {len(all_files)}")
db_files = [x for x in all_files if x.endswith(".db")]
print(f"DB files in pakchunk1 ({len(db_files)}):")
for f in db_files[:20]:
    print(f"  {f}")
