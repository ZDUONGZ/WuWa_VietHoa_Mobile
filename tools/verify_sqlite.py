from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.backends import default_backend

AES_KEY = bytes.fromhex('6F80948821CA338739A24D4D9F778BCAC0996B2EF2A73897A789C68AFF05174E')

def decrypt_aes(data, key):
    cipher = Cipher(algorithms.AES(key), modes.ECB(), backend=default_backend())
    decryptor = cipher.decryptor()
    return decryptor.update(data) + decryptor.finalize()

pak_path = r"d:\Dự án Việt Hóa WuWa\extracted\pakchunk2-Android_ASTC.pak"
with open(pak_path, "rb") as f:
    f.seek(53)
    raw_file = f.read(64)
    dec = decrypt_aes(raw_file, AES_KEY)
    print("Decrypted 64 bytes:", dec[:32])
    if b"SQLite format 3" in dec:
        print("🎉🎉🎉 BINGO! SQLITE FORMAT 3 CONFIRMED 100%! 🎉🎉🎉")
