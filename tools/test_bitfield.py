import struct

# In debug_one_entry earlier, for lang_accesspath.db:
# encoded_bytes slice was: 02003000 001d042708000000 f00200700000 ...
# data was uint32: 0x00300002
data = 0x00300002
print("data bin:", bin(data))
compressio_name = (data >> 23) & 0x3F
print("compressio_name:", compressio_name)
is_encrypted = bool(data & (1 << 22))
print("is_encrypted:", is_encrypted)
block_count = (data >> 6) & 0xFFFF
print("block_count:", block_count)
block_sz = data & 0x3F
print("block_sz:", block_sz)
