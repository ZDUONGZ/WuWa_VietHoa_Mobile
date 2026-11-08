import sqlite3
import os
import sys

sys.stdout.reconfigure(encoding='utf-8')

# Bảng dịch cho các câu mới của v3.7.x
translations_en = {
    # Guide
    ("lang_guide_new.db", "GuideTips", 21): "Đòn Đánh Thường thứ tư.\nYangyang sẽ nhận được 1 Luồng Gió Chém nếu đòn đánh thường cuối cùng đánh trúng mục tiêu.",
    
    # Quest Tip
    ("lang_multi_text.db", "MultiText", "LevelPlay_147000036_ChildQuestTip_147_8"): "Tiêu diệt Kẻ Lưu Đày",
    ("lang_multi_text.db", "MultiText", "Achievement_400301_Name"): "Bùng Nổ Tiếng Bass!",
    ("lang_multi_text.db", "MultiText", "ChatBubble_Name_80820004"): "Mỗi lúc đều nhớ cậu",
    ("lang_multi_text.db", "MultiText", "Term853737_Title"): "「Tiếng Gọi Vực Sâu」",

    # Weapon Evolve
    ("lang_multi_text.db", "MultiText", "WeaponEvolve_100302_Describe"): "<color=#c49e55>[<te href=800027>Vũ Khí Triệu Hồi</te>]</color>\nTỷ lệ triệu hồi và Bội Số Sát Thương của <color=#2c9366><te href=800024>Lôi Kích Phi Liêm</te></color> được gia tăng.\nLoại: <color=#c49e55>[<te href=800027>Vũ Khí Triệu Hồi</te>]</color>",
    ("lang_multi_text.db", "MultiText", "WeaponEvolve_100402_Describe"): "<color=#c49e55>[<te href=800028>Vũ Khí Chùm Tia</te>]</color>\nPhạm vi và Bội Số Sát Thương của <color=#2c9366><te href=800014>Phong Nhận Cực Điểm</te></color> được gia tăng.\nLoại: <color=#c49e55>[<te href=800028>Vũ Khí Chùm Tia</te>]</color>",
    ("lang_multi_text.db", "MultiText", "WeaponEvolve_100403_Describe"): "<color=#c49e55>[<te href=800028>Vũ Khí Chùm Tia</te>]</color>\nCảm nhận sức mạnh của những đợt sóng. Phạm vi và Bội Số Sát Thương của <color=#2c9366><te href=800014>Phong Nhận Cực Điểm</te></color> được gia tăng thêm nữa.\nLoại: <color=#c49e55>[<te href=800028>Vũ Khí Chùm Tia</te>]</color>",

    # Farm Toy Effects (Sự kiện nông trại/Echo mới)
    ("lang_multi_text.db", "MultiText", "Farm_Toy_Effect_1"): "Khi Dị Tượng trải qua <te href=851005><color=#c79f49>Tiến Bậc</te></color>, tiến độ <te href=851005><color=#c79f49>Tiến Bậc</color></te> tăng thêm {0}.",
    ("lang_multi_text.db", "MultiText", "Farm_Toy_Effect_18"): "Có {0}% tỷ lệ nhận thêm <SapTag=1>{1}</SapTag> {Cus:Sap,S=Dị Tượng P=Dị Tượng SapTag=1} trong <te href=851012><color=#c79f49>Chiêu Mộ Dị Tượng</color></te>.",
    ("lang_multi_text.db", "MultiText", "Farm_Toy_Effect_19"): "Nhận thêm <SapTag=0>{0}</SapTag> lượt làm mới miễn phí trong <te href=851012><color=#c79f49>Chiêu Mộ Dị Tượng</color></te> bắt đầu từ giai đoạn tiếp theo.",
    ("lang_multi_text.db", "MultiText", "Farm_Toy_Effect_28"): "Khi một Dị Tượng trải qua <te href=851005><color=#c79f49>Tiến Bậc</color></te>, tiến độ <te href=851005><color=#c79f49>Tiến Bậc</color></te> của nó tăng thêm {0}.",

    # Phantom Battle Cards (Thẻ bài Dị Tượng)
    ("lang_multi_text.db", "MultiText", "PhantomBattleCardEffect_733009"): "- Khi triển khai Dị Tượng này, nhận <SapTag=0>{0}</SapTag> {Cus:Sap,S=điểm P=điểm SapTag=0} Năng Lượng, thêm tối đa 1 Tuần Lộc Đào Mỏ từ bộ bài vào tay, và tăng SỨC MẠNH cùng THỂ CHẤT của tất cả Dị Tượng thêm {1} trong 1 hiệp.",
    ("lang_multi_text.db", "MultiText", "PhantomBattleCardEffect_733010"): "- Khi triển khai Dị Tượng này, nhận <SapTag=0>{0}</SapTag> {Cus:Sap,S=điểm P=điểm SapTag=0} Năng Lượng, thêm tối đa 1 Nhà Thám Hiểm Không Gian từ bộ bài vào tay, và tăng SỨC MẠNH cùng THỂ CHẤT của tất cả Dị Tượng thêm {1} trong 1 hiệp.",
    ("lang_multi_text.db", "MultiText", "PhantomBattleCardDurable_731010"): "- Nhận <SapTag=0>{0}</SapTag> {Cus:Sap,S=điểm P=điểm SapTag=0} Năng Lượng, rút 1 lá bài, và Tái Cấu Trúc Dị Tượng này.",
    ("lang_multi_text.db", "MultiText", "PhantomBattleCardDurable_733014"): "- Tăng SỨC MẠNH và THỂ CHẤT của Dị Tượng mục tiêu thêm {0} trong <SapTag=1>{1}</SapTag> {Cus:Sap,S=hiệp P=hiệp SapTag=1}.",
    ("lang_multi_text.db", "MultiText", "PhantomBattleCardDurable_736009"): "- Vật phẩm Kỳ Lạ ngay bên trái Dị Tượng này nhận được <SapTag=0>{0}</SapTag> {Cus:Sap,S=lần P=lần SapTag=0} sử dụng Kỹ Năng Kích Hoạt, và được hồi lại thời gian hồi chiêu.",

    # Info Display Theater
    ("lang_infodisplay.db", "InfoDisplay", 30): "<Bình luận số 010>\nHức hức...\n<i>Trăng Vắt Lưng Trời</i> thật là cảm động! Các biên kịch tài năng đến mức nào mới viết nên một câu chuyện thế này chứ! Tôi khóc đến mức không dừng lại được. Nhất định tôi sẽ đến xem lần thứ hai! Hức...\nPhản hồi từ nhà hát: Cảm ơn bạn đã dành tình cảm cho buổi diễn. Chúng tôi rất mong được đón tiếp bạn vào lúc 18:30 Chủ Nhật tuần sau.\n\n<Bình luận số 025>\nVở <i>Bão Tố Phố Cũ</i> đúng là món ăn kèm tuyệt vời! Lần tới tôi có thể mang thêm chút tương ớt dì tôi tự làm để vừa ăn vừa xem kịch được không?\nPhản hồi từ nhà hát: Cảm ơn bạn đã yêu thích buổi diễn. Nhà hát không cấm ăn uống, nhưng xin vui lòng tránh mang các loại thức ăn nặng mùi."
}

# Bản Hán Việt (chỉ khác tên riêng)
translations_hv = dict(translations_en)
translations_hv[("lang_guide_new.db", "GuideTips", 21)] = "Đòn Đánh Thường thứ tư.\nƯơng Ương sẽ nhận được 1 Luồng Gió Chém nếu đòn đánh thường cuối cùng đánh trúng mục tiêu."

def apply_translations(target_dir, trans_dict):
    applied = 0
    for (db_file, table, rid), vn_text in trans_dict.items():
        db_path = os.path.join(target_dir, db_file)
        if not os.path.exists(db_path): continue
        conn = sqlite3.connect(db_path)
        cur = conn.cursor()
        try:
            cur.execute(f"UPDATE `{table}` SET `Content` = ? WHERE `Id` = ?;", (vn_text, rid))
            if cur.rowcount > 0:
                applied += 1
            conn.commit()
        except Exception as e:
            print(f"Lỗi update {db_file} {table} #{rid}: {e}")
        finally:
            conn.close()
    return applied

print("1. Đang áp dụng câu dịch mới cho bản Quốc Tế (latest_en)...")
en_count = apply_translations(r"d:\Dự án Việt Hóa WuWa\latest_en\Client\Content\Aki\ConfigDB\en", translations_en)
print(f"  -> Đã cập nhật {en_count} câu dịch mới vào bản Quốc Tế.")

print("2. Đang áp dụng câu dịch mới cho bản Hán Việt (latest_hanviet)...")
hv_count = apply_translations(r"d:\Dự án Việt Hóa WuWa\latest_hanviet\Client\Content\Aki\ConfigDB\en", translations_hv)
print(f"  -> Đã cập nhật {hv_count} câu dịch mới vào bản Hán Việt.")
