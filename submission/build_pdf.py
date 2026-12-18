"""Build a compact, readable PDF from the accompanying submission Markdown."""
from pathlib import Path
import re
import textwrap

ROOT = Path(__file__).resolve().parent
SOURCE = ROOT / "SSED-ESE-Set-B-Deployment-and-Monitoring.md"
TARGET = ROOT / "SSED-ESE-Set-B-Deployment-and-Monitoring.pdf"
PAGE_W, PAGE_H = 612, 792
LEFT, RIGHT, TOP, BOTTOM = 54, 54, 735, 54
TEXT_W = PAGE_W - LEFT - RIGHT


def clean(value):
    value = re.sub(r"\*\*(.*?)\*\*", r"\1", value)
    value = re.sub(r"\*(.*?)\*", r"\1", value)
    value = re.sub(r"`([^`]*)`", r"\1", value)
    return value.replace("→", "->").replace("—", "-").replace("–", "-")


def parse_markdown(text):
    raw = text.splitlines()
    blocks = []
    i = 0
    while i < len(raw):
        line = raw[i].strip()
        if not line:
            i += 1
            continue
        if line.startswith("```"):
            language = line[3:].strip()
            i += 1
            code = []
            while i < len(raw) and not raw[i].strip().startswith("```"):
                code.append(raw[i].rstrip())
                i += 1
            blocks.append(("code", "\n".join(code), language))
            i += 1
        elif line.startswith("|"):
            rows = []
            while i < len(raw) and raw[i].strip().startswith("|"):
                row = [clean(cell.strip()) for cell in raw[i].strip().strip("|").split("|")]
                if not all(re.fullmatch(r"[-: ]+", cell or " ") for cell in row):
                    rows.append(row)
                i += 1
            blocks.append(("table", rows, ""))
        elif line.startswith("### "):
            blocks.append(("h3", clean(line[4:]), "")); i += 1
        elif line.startswith("## "):
            blocks.append(("h2", clean(line[3:]), "")); i += 1
        elif line.startswith("# "):
            blocks.append(("h1", clean(line[2:]), "")); i += 1
        elif re.match(r"^[-*] ", line):
            blocks.append(("bullet", clean(line[2:]), "")); i += 1
        elif re.match(r"^\d+\. ", line):
            match = re.match(r"^(\d+)\. (.*)$", line)
            blocks.append(("number", clean(match.group(2)), match.group(1))); i += 1
        else:
            paragraph = [line]
            i += 1
            while i < len(raw) and raw[i].strip() and not raw[i].lstrip().startswith(("#", "|", "```")) and not re.match(r"^([-*] |\d+\. )", raw[i].strip()):
                paragraph.append(raw[i].strip()); i += 1
            blocks.append(("p", clean(" ".join(paragraph)), ""))
    return blocks


blocks = parse_markdown(SOURCE.read_text(encoding="utf-8"))
pages = []
commands = []
y = TOP


def start_page():
    global commands, y
    commands = [
        "0.08 0.20 0.34 rg", f"0 {PAGE_H-40} {PAGE_W} 40 re f",
        "BT /F2 9 Tf 1 1 1 rg 54 766 Td (SSED ESE SET B  |  DEPLOYMENT AND MONITORING) Tj ET",
        "0.10 0.32 0.48 rg", f"54 34 {PAGE_W-108} 0.7 re f",
    ]
    y = TOP


def finish_page():
    page_no = len(pages) + 1
    commands.append(f"BT /F1 8 Tf 0.35 0.40 0.45 rg 500 20 Td (Page {page_no}) Tj ET")
    pages.append("\n".join(commands))


def ensure(height):
    global commands, y
    if y - height < BOTTOM:
        finish_page()
        start_page()


def pdf_string(value):
    value = value.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
    return value.encode("cp1252", errors="replace").decode("cp1252")


def draw_lines(lines, font="F1", size=10, leading=14, x=LEFT, color="0.13 0.16 0.19"):
    global y
    for line in lines:
        ensure(leading)
        commands.append(f"BT /{font} {size} Tf {color} rg {x} {y} Td ({pdf_string(line)}) Tj ET")
        y -= leading


start_page()
for kind, value, extra in blocks:
    if kind == "h1":
        ensure(50)
        draw_lines(textwrap.wrap(value, 64), "F2", 20, 25, LEFT, "0.08 0.20 0.34")
        y -= 7
    elif kind == "h2":
        ensure(36)
        y -= 3
        draw_lines(textwrap.wrap(value, 78), "F2", 14, 18, LEFT, "0.05 0.34 0.50")
        y -= 3
    elif kind == "h3":
        ensure(27)
        draw_lines(textwrap.wrap(value, 85), "F2", 11, 15, LEFT, "0.08 0.20 0.34")
    elif kind == "code":
        code_lines = []
        for code_line in value.splitlines():
            code_lines.extend(textwrap.wrap(code_line, 91, break_long_words=True, break_on_hyphens=False) or [""])
        height = 12 * len(code_lines) + 12
        if height > PAGE_H - TOP - BOTTOM:
            code_lines = [part for line in code_lines for part in textwrap.wrap(line, 76)]
            height = 11 * len(code_lines) + 12
        ensure(min(height, PAGE_H - TOP - BOTTOM))
        commands.append(f"0.95 0.96 0.97 rg {LEFT-5} {y-height+4} {TEXT_W+10} {height} re f")
        y -= 7
        draw_lines(code_lines, "F3", 8.5, 11, LEFT+4, "0.10 0.15 0.19")
        y -= 9
    elif kind == "bullet" or kind == "number":
        prefix = "• " if kind == "bullet" else f"{extra}. "
        lines = textwrap.wrap(value, 91, subsequent_indent="  ", break_long_words=True, break_on_hyphens=False)
        if lines:
            lines[0] = prefix + lines[0]
        draw_lines(lines, "F1", 9.5, 13, LEFT+8)
    elif kind == "table":
        if not value:
            continue
        col_count = max(len(row) for row in value)
        if col_count == 2:
            widths = [130, TEXT_W-130]
        elif col_count == 3:
            widths = [46, 230, TEXT_W-276]
        else:
            widths = [TEXT_W/col_count]*col_count
        for row_idx, row in enumerate(value):
            row = row + [""]*(col_count-len(row))
            cell_lines = []
            for c, cell in enumerate(row):
                max_chars = max(12, int(widths[c]/5.0))
                cell_lines.append(textwrap.wrap(cell, max_chars, break_long_words=True, break_on_hyphens=False) or [""])
            row_h = max(len(cell) for cell in cell_lines)*11 + 8
            ensure(row_h)
            if row_idx == 0:
                commands.append(f"0.88 0.93 0.96 rg {LEFT} {y-row_h+3} {TEXT_W} {row_h} re f")
            x = LEFT + 5
            for c, cell in enumerate(cell_lines):
                for j, cell_line in enumerate(cell):
                    commands.append(f"BT /{'F2' if row_idx == 0 else 'F1'} 8.5 Tf 0.13 0.16 0.19 rg {x} {y-11*j} Td ({pdf_string(cell_line)}) Tj ET")
                x += widths[c]
            y -= row_h
        y -= 7
    else:
        lines = textwrap.wrap(value, 96, break_long_words=True, break_on_hyphens=False)
        draw_lines(lines or [""], "F1", 9.5, 13)
        y -= 4
finish_page()


objects = []
def add(obj):
    objects.append(obj if isinstance(obj, bytes) else obj.encode("cp1252", errors="replace"))
    return len(objects)


catalog_id = add(b"")
pages_id = add(b"")
font1 = add(b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>")
font2 = add(b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>")
font3 = add(b"<< /Type /Font /Subtype /Type1 /BaseFont /Courier /Encoding /WinAnsiEncoding >>")
page_ids = []
for page_content in pages:
    stream = page_content.encode("cp1252", errors="replace")
    stream_id = add(b"<< /Length " + str(len(stream)).encode() + b" >>\nstream\n" + stream + b"\nendstream")
    page_id = add(f"<< /Type /Page /Parent {pages_id} 0 R /MediaBox [0 0 {PAGE_W} {PAGE_H}] /Resources << /Font << /F1 {font1} 0 R /F2 {font2} 0 R /F3 {font3} 0 R >> >> /Contents {stream_id} 0 R >>")
    page_ids.append(page_id)
objects[catalog_id-1] = f"<< /Type /Catalog /Pages {pages_id} 0 R >>".encode()
objects[pages_id-1] = f"<< /Type /Pages /Kids [{' '.join(f'{pid} 0 R' for pid in page_ids)}] /Count {len(page_ids)} >>".encode()

pdf = bytearray(b"%PDF-1.4\n%\xe2\xe3\xcf\xd3\n")
offsets = [0]
for obj_id, obj in enumerate(objects, 1):
    offsets.append(len(pdf))
    pdf.extend(f"{obj_id} 0 obj\n".encode())
    pdf.extend(obj)
    pdf.extend(b"\nendobj\n")
xref = len(pdf)
pdf.extend(f"xref\n0 {len(objects)+1}\n0000000000 65535 f \n".encode())
for offset in offsets[1:]:
    pdf.extend(f"{offset:010d} 00000 n \n".encode())
pdf.extend(f"trailer\n<< /Size {len(objects)+1} /Root {catalog_id} 0 R >>\nstartxref\n{xref}\n%%EOF\n".encode())
TARGET.write_bytes(pdf)
print(f"Created {TARGET} ({len(pdf)} bytes; {len(pages)} pages)")
