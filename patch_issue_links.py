from docx import Document

doc = Document('2025_SOFT2412_Sprint_Report3.docx')
for p in doc.paragraphs:
    if p.text.strip().startswith('Issue links:'):
        for r in p.runs:
            r.text = ''
        p.add_run('Issue links: US-A7, US-A4, US-B4, US-C5 moved to Done with commit/PR references.')
        break

doc.save('2025_SOFT2412_Sprint_Report3.docx')
print('updated issue links')
