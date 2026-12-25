# -*- coding: utf-8 -*-
"""Fetch car photos from Bing image search and store them locally.

Usage: python tools/fetch_car_images.py [ids]
Outputs JPEG files into frontend/public/cars/car_<id>.jpg
"""
import html as H
import io
import json
import os
import re
import sys
import time
import urllib.parse
import urllib.request

from PIL import Image

BASE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_DIR = os.path.join(BASE, "frontend", "public", "cars")
UA = ("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
      "(KHTML, like Gecko) Chrome/120.0 Safari/537.36")

# (id, keyword that must appear in the result title, search query)
CARS = [
    (1, "朗逸", "朗逸"),
    (2, "卡罗拉", "卡罗拉"),
    (3, "CR-V", "本田CR-V"),
    (4, "汉兰达", "汉兰达"),
    (5, "GL8", "别克GL8"),
    (6, "宝马5系", "宝马5系"),
    (7, "Model 3", "特斯拉Model 3"),
    (8, "汉", "比亚迪汉EV"),
    (9, "轩逸", "轩逸"),
    (10, "思域", "思域"),
    (11, "速腾", "速腾"),
    (12, "星瑞", "吉利星瑞"),
    (13, "RAV4", "丰田RAV4"),
    (14, "途观", "大众途观L"),
    (15, "H6", "哈弗H6"),
    (16, "GLC", "奔驰GLC"),
    (17, "赛那", "赛那"),
    (18, "奥德赛", "奥德赛"),
    (19, "E级", "奔驰E级"),
    (20, "A6", "奥迪A6L"),
    (21, "Model Y", "特斯拉Model Y"),
    (22, "理想L7", "理想L7"),
    (23, "秦", "比亚迪秦PLUS"),
    (24, "M7", "问界M7"),
]


def bing_results(query):
    """Return list of (title, murl) from Bing image search."""
    url = ("https://www.bing.com/images/search?q=" + urllib.parse.quote(query)
           + "&form=HDRSC2&first=1")
    req = urllib.request.Request(url, headers={
        "User-Agent": UA,
        "Accept-Language": "zh-CN,zh;q=0.9,en;q=0.8",
    })
    raw = urllib.request.urlopen(req, timeout=25).read()
    text = raw.decode("utf-8", "ignore")
    out = []
    for it in re.findall(r'\bm="(\{[^"]+\})"', text):
        try:
            j = json.loads(H.unescape(it))
            out.append((j.get("t", "") or "", j.get("murl", "") or ""))
        except Exception:
            pass
    return out


def download(url, timeout=20):
    req = urllib.request.Request(url, headers={
        "User-Agent": UA,
        "Referer": "https://www.bing.com/",
        "Accept": "image/avif,image/webp,image/png,image/jpeg,*/*;q=0.8",
    })
    return urllib.request.urlopen(req, timeout=timeout).read()


def try_image(url, out_path):
    low = url.lower().split("?")[0]
    if low.endswith((".svg", ".ico", ".gif")):
        return False
    try:
        data = download(url)
        if len(data) < 8000:
            return False
        im = Image.open(io.BytesIO(data))
        w, h = im.size
        if w < 400 or h < 240:
            return False
        if getattr(im, "n_frames", 1) > 1:
            im.seek(0)
        if im.mode != "RGB":
            im = im.convert("RGB")
        if w > 800:
            nh = int(h * 800 / w)
            im = im.resize((800, nh), Image.LANCZOS)
        im.save(out_path, "JPEG", quality=82, optimize=True)
        return True
    except Exception:
        return False


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    only = None
    if len(sys.argv) > 1:
        only = set(int(x) for x in sys.argv[1].split(","))
    report = []
    for cid, kw, query in CARS:
        if only and cid not in only:
            continue
        out_path = os.path.join(OUT_DIR, "car_%d.jpg" % cid)
        ok = False
        try:
            results = bing_results(query)
        except Exception as e:
            report.append((cid, "search-fail: %s" % e))
            continue
        # prefer results whose title mentions the model keyword
        preferred = [m for t, m in results if kw.lower() in t.lower()]
        others = [m for t, m in results if m not in preferred]
        for u in (preferred + others)[:14]:
            if try_image(u, out_path):
                report.append((cid, "ok[%s] %s" % ("title" if u in preferred else "other", u[:80])))
                ok = True
                break
        if not ok:
            report.append((cid, "FAILED (%d results, %d titled)" % (len(results), len(preferred))))
        time.sleep(0.8)
    for cid, msg in report:
        print(cid, msg)
    print("DONE")


if __name__ == "__main__":
    main()
