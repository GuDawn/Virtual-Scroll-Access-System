import sys
from docx import Document

doc = Document('2025_SOFT2412_Sprint_Report3.docx')
for p in doc.paragraphs:
    if 'CI Pipeline' in p.text and 'Sprint 2' in p.text:
        for r in p.runs:
            r.text = ''
        p.add_run('CI Pipeline — Sprint 3 Quality Gate')
        break

doc.save('2025_SOFT2412_Sprint_Report3.docx')
print('updated CI pipeline label')
