import sys
from docx import Document

SRC = sys.argv[1]
doc = Document(SRC)
print("PARAGRAPHS:", len(doc.paragraphs))
print("TABLES:", len(doc.tables))
for i, t in enumerate(doc.tables):
    hdr = " | ".join(c.text.strip()[:28] for c in t.rows[0].cells)
    print(f"T{i}: {len(t.rows)}x{len(t.columns)} :: {hdr}")
print("=" * 80)
for i, p in enumerate(doc.paragraphs):
    txt = p.text.strip()
    if txt:
        print(f"[{i}] <{p.style.name}> {txt[:160]}")
