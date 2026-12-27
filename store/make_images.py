"""Makes the Google Play images from the app screens. Usage in store/README.md."""
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).parent
BLUE, WHITE, ORANGE = "#1B5FB4", "#FFFFFF", "#FF702A"
FONT = "/usr/share/fonts/truetype/noto/NotoSans-Bold.ttf"
SIZE = (1080, 1920)

TEXTS = {
    "pt-BR": {
        "feed": "Veja como é morar lá antes de alugar",
        "review": "Leia tudo e tire dúvidas nos comentários",
        "search": "Procure por país, estado e cidade",
        "results": "Inclui estadias do Airbnb",
        "write": "Conte como foi a sua experiência",
        "banner": "Quem já morou\nconta como é",
    },
    "en-US": {
        "feed": "See what it is like to live there first",
        "review": "Read it all and ask in the comments",
        "search": "Search by country, state and city",
        "results": "Airbnb stays included",
        "write": "Share how your stay was",
        "banner": "Hear it from people\nwho lived there",
    },
}


def wrap(draw, text, font, width):
    lines = [""]
    for word in text.split():
        longer = f"{lines[-1]} {word}".strip()
        if draw.textlength(longer, font) <= width:
            lines[-1] = longer
        else:
            lines.append(word)
    return "\n".join(lines)


def rounded(image, radius):
    mask = Image.new("L", image.size)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, image.width - 1, image.height - 1), radius, fill=255)
    return mask


def screenshot(source, text, target):
    canvas = Image.new("RGB", SIZE, BLUE)
    draw = ImageDraw.Draw(canvas)
    font = ImageFont.truetype(FONT, 68)
    draw.multiline_text((SIZE[0] / 2, 165), wrap(draw, text, font, 940), WHITE, font, "mm", 14, "center")
    screen = Image.open(source).convert("RGB")
    height = SIZE[1] - 330 - 50
    screen = screen.resize((round(screen.width * height / screen.height), height), Image.LANCZOS)
    canvas.paste(screen, ((SIZE[0] - screen.width) // 2, 330), rounded(screen, 44))
    canvas.save(target, optimize=True)


def banner(text, target):
    canvas = Image.new("RGB", (1024, 500), BLUE)
    draw = ImageDraw.Draw(canvas)
    icon = Image.open(HERE / "icon-512.png").convert("RGB").resize((400, 400), Image.LANCZOS)
    canvas.paste(icon, (590, 50))
    draw.text((70, 130), "Habitold", WHITE, ImageFont.truetype(FONT, 92), "lm")
    draw.rounded_rectangle((72, 205, 172, 215), 5, fill=ORANGE)
    draw.multiline_text((70, 250), text, WHITE, ImageFont.truetype(FONT, 50), spacing=10)
    canvas.save(target, optimize=True)


if __name__ == "__main__":
    screens = Path(sys.argv[1])
    for language, texts in TEXTS.items():
        for number, name in enumerate(("feed", "review", "search", "results", "write"), 1):
            screenshot(screens / f"{language}-{name}.png", texts[name], HERE / language / f"{number}-{name}.png")
        banner(texts["banner"], HERE / language / "banner-1024x500.png")
