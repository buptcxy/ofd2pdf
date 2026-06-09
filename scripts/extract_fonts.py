from pathlib import Path

from fontTools.ttLib import TTCollection


TTC_PATH = Path("/usr/share/fonts/truetype/wqy/wqy-zenhei.ttc")
OUTPUT_DIR = Path("/output/fonts")


def font_family_name(font):
    for record in font["name"].names:
        if record.nameID == 1:
            try:
                return record.toUnicode()
            except Exception:
                continue
    return ""


def save_font(font, filename):
    target = OUTPUT_DIR / filename
    font.save(target)
    print(f"Saved {target}")


def main():
    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

    collection = TTCollection(TTC_PATH)
    fallback_font = None
    saved_simhei = False
    saved_simsun = False

    for index, font in enumerate(collection.fonts):
        name = font_family_name(font)
        print(f"Font {index}: {name}")

        if fallback_font is None:
            fallback_font = font

        if "Micro Hei" in name and not saved_simhei:
            save_font(font, "SimHei.ttf")
            saved_simhei = True

        if "Zen Hei" in name and "Sharp" not in name and not saved_simsun:
            save_font(font, "SimSun.ttf")
            saved_simsun = True

    if fallback_font is None:
        raise RuntimeError(f"No fonts found in {TTC_PATH}")

    if not saved_simhei:
        print("SimHei match not found; using first font as fallback")
        save_font(fallback_font, "SimHei.ttf")

    if not saved_simsun:
        print("SimSun match not found; using first font as fallback")
        save_font(fallback_font, "SimSun.ttf")


if __name__ == "__main__":
    main()
