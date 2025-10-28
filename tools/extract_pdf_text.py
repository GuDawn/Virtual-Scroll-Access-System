import sys
import os
from typing import List

try:
    from pypdf import PdfReader
except Exception as e:
    print("Missing dependency pypdf. Install with: python -m pip install pypdf", file=sys.stderr)
    raise


def extract_to_txt(pdf_path: str) -> str:
    base, _ = os.path.splitext(pdf_path)
    out_path = base + ".txt"
    reader = PdfReader(pdf_path)
    text_parts: List[str] = []
    for page in reader.pages:
        try:
            txt = page.extract_text() or ""
            text_parts.append(txt)
            text_parts.append("\n\n")
        except Exception:
            # Skip problematic pages gracefully
            pass
    with open(out_path, "w", encoding="utf-8") as fp:
        fp.write("".join(text_parts))
    return out_path


def main(argv: List[str]) -> int:
    if len(argv) < 2:
        print("Usage: python tools/extract_pdf_text.py <file1.pdf> [file2.pdf ...]")
        return 2
    for pdf in argv[1:]:
        out = extract_to_txt(pdf)
        print(out)
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv))

