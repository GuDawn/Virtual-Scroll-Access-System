from docx import Document

doc=Document('2025_SOFT2412_Sprint_Report3_updated.docx')
for p in doc.paragraphs:
    if 'Board snapshot' in p.text and 'Sprint 3' in p.text:
        p.text='Board snapshot: Sprint 3 “Done” column with US-A7, US-B4, US-C5, US-A8, US-C6 (evidence in section 2.1).'
        break

doc.save('2025_SOFT2412_Sprint_Report3_updated.docx')
print('updated board snapshot line')
