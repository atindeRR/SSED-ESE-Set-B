"""Render every report page and record mechanical layout checks for visual review."""
import argparse
import json
from pathlib import Path

import pymupdf

parser = argparse.ArgumentParser()
parser.add_argument("pdf", type=Path)
args = parser.parse_args()
document = pymupdf.open(args.pdf)
results = []
for index, page in enumerate(document):
    output = args.pdf.with_name(f"{args.pdf.stem}-preview-{index + 1:03d}.png")
    page.get_pixmap(matrix=pymupdf.Matrix(1.5, 1.5)).save(output)
    text = page.get_text()
    outside = []
    for block in page.get_text("blocks"):
        x0, y0, x1, y1 = block[:4]
        if x0 < -1 or y0 < -1 or x1 > page.rect.width + 1 or y1 > page.rect.height + 1:
            outside.append(list(block[:4]))
    results.append({
        "page": index + 1,
        "width": page.rect.width,
        "height": page.rect.height,
        "text_characters": len(text.strip()),
        "links": len(page.get_links()),
        "out_of_page_blocks": outside,
        "render": str(output.resolve()),
    })
    if not text.strip() or outside:
        raise ValueError(f"Empty page or text outside page: {index + 1}")
    if abs(page.rect.width - 595.28) > 2 or abs(page.rect.height - 841.89) > 2:
        raise ValueError(f"Page {index + 1} is not A4")
inspection = args.pdf.parents[1] / "evidence" / "pdf-inspection.json"
inspection.write_text(json.dumps(results, indent=2), encoding="utf-8")
print(f"Rendered {len(document)} A4 pages. Review every preview visually before delivery.")
