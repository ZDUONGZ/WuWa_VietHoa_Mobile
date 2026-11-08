path = r"d:\Dự án Việt Hóa WuWa\latest_en_extracted\Client\Content\Aki\ConfigDB\en\lang_role.db"
with open(path, "rb") as f:
    data = f.read(100)
    print("Header:", data[:32])
