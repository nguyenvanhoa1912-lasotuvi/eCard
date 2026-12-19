"""Chuẩn hoá khung gốc (PNG lớn) thành JPEG 1080×1350 + ảnh nhỏ, và ghi docs/frames/index.json.
Dùng: python3 build_remote_frames.py <thư mục ảnh gốc> <repo eCard>
"""
import json, os, sys
from PIL import Image

src, repo = sys.argv[1], sys.argv[2]
out = os.path.join(repo, "docs", "frames")
os.makedirs(out, exist_ok=True)

XMAS_END = "2026-12-31"
NY_END = "2027-02-28"  # in sẵn "Chúc mừng năm mới 2027": dùng cho Tết dương lịch và Tết Đinh Mùi

NOEL = dict(occ=["CHRISTMAS"], title="#A51F24", body="#2D4A2E", orn="#B08A3E", exp=XMAS_END)
NY = dict(occ=["NEW_YEAR", "TET"], title="#B01E23", body="#5A2A1E", orn="#C9A24E", exp=NY_END)

FRAMES = [
    ("noel26_01", "Nhà thờ · tượng Mẹ", NOEL, (0.14, 0.31, 0.86, 0.51)),
    ("noel26_02", "Nhà thờ đá", NOEL, (0.14, 0.31, 0.86, 0.56)),
    ("noel26_03", "Nhà thờ · đường làng", NOEL, (0.14, 0.31, 0.86, 0.55)),
    ("noel26_04", "Nhà thờ trắng", NOEL, (0.15, 0.30, 0.85, 0.50)),
    ("noel26_05", "Nhà thờ trắng · tượng", NOEL, (0.15, 0.30, 0.85, 0.50)),
    ("noel26_06", "Nhà thờ Lớn", NOEL, (0.15, 0.30, 0.85, 0.50)),
    ("noel26_07", "Phố Noel Hà Nội", NOEL, (0.14, 0.33, 0.86, 0.60)),
    ("noel26_08", "Phố Noel Sài Gòn", NOEL, (0.14, 0.33, 0.86, 0.54)),
    ("ny27_01", "Nhà thờ Đức Bà", NY, (0.12, 0.34, 0.88, 0.54)),
    ("ny27_02", "Phố hoa Sài Gòn", NY, (0.12, 0.34, 0.88, 0.60)),
    ("ny27_03", "Ô Quan Chưởng", NY, (0.12, 0.34, 0.88, 0.60)),
    ("ny27_04", "Phố cổ Hội An", NY, (0.12, 0.34, 0.88, 0.62)),
    ("ny27_05", "Hội cờ người", NY, (0.12, 0.34, 0.88, 0.62)),
    ("ny27_06", "Chùa Thiên Mụ", NY, (0.12, 0.34, 0.88, 0.60)),
    ("ny27_07", "Chợ Bến Thành", NY, (0.12, 0.34, 0.88, 0.55)),
    ("ny27_08", "Tháp Chàm", NY, (0.12, 0.34, 0.88, 0.56)),
    ("ny27_09", "Chùa Một Cột", NY, (0.12, 0.34, 0.88, 0.61)),
    ("ny27_10", "Cửa thành cổ", NY, (0.12, 0.34, 0.88, 0.62)),
    ("ny27_11", "Non nước · chùa", NY, (0.12, 0.34, 0.88, 0.61)),
    ("ny27_12", "Chợ nổi miền Tây", NY, (0.12, 0.34, 0.88, 0.62)),
    ("ny27_13", "Đền tưởng niệm", NY, (0.12, 0.34, 0.88, 0.62)),
    ("ny27_14", "Tranh làng quê", NY, (0.12, 0.34, 0.88, 0.62)),
    ("ny27_15", "Vịnh Hạ Long", NY, (0.12, 0.34, 0.88, 0.62)),
    ("ny27_16", "Ruộng bậc thang", NY, (0.12, 0.34, 0.88, 0.62)),
]

idx = []
for fid, label, g, area in FRAMES:
    im = Image.open(os.path.join(src, fid + ".png")).convert("RGB")
    full = im.resize((1080, 1350), Image.LANCZOS)
    full.save(os.path.join(out, fid + ".jpg"), "JPEG", quality=82, progressive=True)
    full.resize((216, 270), Image.LANCZOS).save(os.path.join(out, fid + "_t.jpg"), "JPEG", quality=80)
    idx.append(dict(id=fid, label=label, occasions=g["occ"], area=list(area),
                    title=g["title"], body=g["body"], ornament=g["orn"],
                    hideTitle=True, dark=False, expires=g["exp"]))

with open(os.path.join(out, "index.json"), "w", encoding="utf-8") as f:
    json.dump(dict(version=1, frames=idx), f, ensure_ascii=False, indent=1)
tot = sum(os.path.getsize(os.path.join(out, x)) for x in os.listdir(out))
# GitHub Pages có thể phục vụ từ thư mục gốc hoặc /docs → giữ bản sao ở cả hai nơi.
import shutil
root = os.path.join(repo, "frames")
shutil.rmtree(root, ignore_errors=True)
shutil.copytree(out, root)
print(len(idx), "khung,", round(tot / 1e6, 2), "MB")
