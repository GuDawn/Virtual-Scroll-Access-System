from docx import Document

path='2025_SOFT2412_Sprint_Report3_updated.docx'
doc=Document(path)

# Identify the region near the old textual sequences: look for 'Class Diagram' and purge preceding arrow lines
cls_idx=None
for i,p in enumerate(doc.paragraphs):
    if 'Class Diagram' in p.text:
        cls_idx=i
        break

if cls_idx is not None:
    # scan backwards up to 30 paras; remove paras that look like old sequence lines
    import re
    arrow_pat=re.compile(r'(->|→)')
    rm=[]
    for i in range(max(0, cls_idx-30), cls_idx):
        t=doc.paragraphs[i].text.strip()
        if '/api/' in t and arrow_pat.search(t):
            rm.append(i)
        # also headers starting with 'Sequence (US-'
        if t.startswith('Sequence (US-') or t.startswith('Sequence (US‑'):
            rm.append(i)
    for i in reversed(rm):
        q=doc.paragraphs[i]
        q._element.getparent().remove(q._element)

# Save
doc.save(path)
print('purged old textual sequence block')
