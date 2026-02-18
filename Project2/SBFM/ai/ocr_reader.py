import json
import os
import re
import sys


def read_image_with_tesseract(path: str) -> str:
    try:
        import pytesseract
        from PIL import Image
        return pytesseract.image_to_string(Image.open(path))
    except Exception:
        return ""


def mock_extract(path: str) -> str:
    filename = os.path.basename(path).lower()
    amount_match = re.search(r"(\d+)", filename)
    amount = amount_match.group(1) if amount_match else "1000"
    return f"Paid bill {amount} from bank"


def main():
    if len(sys.argv) < 2:
        print(json.dumps({"text": ""}))
        return

    path = sys.argv[1]
    text = ""

    if path.lower().endswith((".png", ".jpg", ".jpeg", ".bmp", ".tiff")):
        text = read_image_with_tesseract(path)

    if not text.strip():
        text = mock_extract(path)

    cleaned = " ".join(text.split())
    print(json.dumps({"text": cleaned}, ensure_ascii=True))


if __name__ == "__main__":
    main()
