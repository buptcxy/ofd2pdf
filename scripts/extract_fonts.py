from pathlib import Path

from fontTools.ttLib import TTCollection, TTFont


FONT_CANDIDATES = [
    Path("/usr/share/fonts/truetype/arphic/uming.ttc"),
    Path("/usr/share/fonts/truetype/arphic/uming.ttf"),
    Path("/usr/share/fonts/opentype/arphic/uming.ttc"),
]
OUTPUT_DIR = Path("/output/fonts")


def first_existing_font():
    for path in FONT_CANDIDATES:
        if path.exists():
            return path
    raise RuntimeError(
        "No UMing font found. Expected fonts-arphic-uming to provide uming.ttc."
    )


def font_family_name(font):
    for record in font["name"].names:
        if record.nameID == 1:
            try:
                return record.toUnicode()
            except Exception:
                continue
    return ""


def load_first_font(path):
    if path.suffix.lower() == ".ttc":
        collection = TTCollection(path)
        for index, font in enumerate(collection.fonts):
            print(f"Font {index}: {font_family_name(font)}")
        if not collection.fonts:
            raise RuntimeError(f"No fonts found in {path}")
        return collection.fonts[0]

    font = TTFont(path)
    print(f"Font: {font_family_name(font)}")
    return font


def save_font(font, filename):
    target = OUTPUT_DIR / filename
    font.save(target)
    print(f"Saved {target}")


def main():
    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

    font_path = first_existing_font()
    print(f"Using font source: {font_path}")
    font = load_first_font(font_path)

    # Keep Render visually close to macOS local output: use a Ming/Song-style
    # regular font for both Songti and STSong, and do not emit SimHei.ttf.
    save_font(font, "SimSun.ttf")
    save_font(font, "STSong.ttf")


if __name__ == "__main__":
    main()
