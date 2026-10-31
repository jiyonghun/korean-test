"""Generate Android launcher/header assets from the approved Korean Word Master icon."""
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / "assets/branding/korean-word-master-app-icon.png"
RES = ROOT / "android/app/src/main/res"
GREEN = (153, 193, 50, 255)
SIZES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}


def rounded_source(source: Image.Image) -> Image.Image:
    result = source.convert("RGBA")
    mask = Image.new("L", result.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle(
        (0, 0, result.width - 1, result.height - 1),
        radius=int(result.width * 0.14),
        fill=255,
    )
    result.putalpha(mask)
    return result


def resize(image: Image.Image, size: int) -> Image.Image:
    return image.resize((size, size), Image.Resampling.LANCZOS)


def main() -> None:
    source = Image.open(SOURCE)
    assert source.size == (1254, 1254)
    rounded = rounded_source(source)

    header = resize(rounded, 256)
    header_path = RES / "drawable-nodpi/korean_word_master_logo.png"
    header_path.parent.mkdir(parents=True, exist_ok=True)
    header.save(header_path, optimize=True)

    for density, size in SIZES.items():
        folder = RES / f"mipmap-{density}"
        folder.mkdir(parents=True, exist_ok=True)
        resize(rounded, size).save(folder / "ic_launcher.png", optimize=True)

        round_icon = resize(source.convert("RGBA"), size)
        circle = Image.new("L", (size, size), 0)
        ImageDraw.Draw(circle).ellipse((0, 0, size - 1, size - 1), fill=255)
        round_icon.putalpha(circle)
        round_icon.save(folder / "ic_launcher_round.png", optimize=True)

        foreground_size = int(size * 2.25)
        foreground = Image.new("RGBA", (foreground_size, foreground_size), (0, 0, 0, 0))
        content_size = int(foreground_size * 0.78)
        content = resize(rounded, content_size)
        offset = (foreground_size - content_size) // 2
        foreground.alpha_composite(content, (offset, offset))
        foreground.save(folder / "ic_launcher_foreground.png", optimize=True)

    print("PASS: Korean Word Master header, legacy, round and adaptive foreground assets generated")


if __name__ == "__main__":
    main()
