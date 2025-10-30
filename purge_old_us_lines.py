from docx import Document

src='2025_SOFT2412_Sprint_Report3_updated.docx'
out='2025_SOFT2412_Sprint_Report3_updated.docx'
doc=Document(src)

patterns=['US-C4 (','US-B2 (','US-B3 (','US-A4 (','US-A5 (','US-A6 (','E.g. of our User story US-C4']

for p in list(doc.paragraphs):
    t=p.text
    if any(s in t for s in patterns):
        # clear paragraph
        for r in p.runs:
            r.text=''

# also replace stray mentions like 'Admin list view delivered...' to sprint3 updates
for p in doc.paragraphs:
    t=p.text
    if 'Admin list view delivered' in t:
        for r in p.runs: r.text=''
    if 'Finished wiring in-place download' in t or 'Dawn to ensure Jenkins green and coverage' in t or 'Owner-only edit/delete' in t or 'Per-scroll stats endpoint' in t or 'Profile view/update' in t:
        for r in p.runs: r.text=''

# save
doc.save(out)
print('purged old sprint-2 user story lines')
