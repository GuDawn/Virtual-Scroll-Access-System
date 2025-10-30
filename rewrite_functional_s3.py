from docx import Document

doc=Document('2025_SOFT2412_Sprint_Report3_updated.docx')

# Find Functional delivered section
idx_del=None
for i,p in enumerate(doc.paragraphs):
    if p.text.strip().startswith('Functional (delivered)'):
        idx_del=i; break

if idx_del is not None:
    # overwrite next few lines with Sprint 3 delivered list
    delivered=[
        'Avatar upload & display (A7): JPEG/PNG ≤2MB; POST /api/users/{id}/photo and GET /api/users/{id}/photo; UI shows avatar and handles errors.',
        'Paginated browsing & search (B4): GET /api/scrolls/page and /searchPage?filters with page metadata (content,totalElements,page,size).',
        'Inline preview on list view (C5): GET /api/scrolls/{id}/preview streams inline without incrementing download count; supports image/text fallbacks.',
        'Admin management (A8): PATCH /api/users/{id}/type and DELETE /api/users/{id}; UI actions wired; RBAC enforced at controller level.',
        'Validation & feedback: strong registration password rules; duplicate custom ID (409) and field errors surfaced in UI.',
    ]
    # replace up to 6 lines after header
    j=idx_del+1
    for line in delivered:
        if j < len(doc.paragraphs):
            doc.paragraphs[j].text=line
        else:
            doc.add_paragraph(line)
        j+=1

# Functional partial/planned
idx_pl=None
for i,p in enumerate(doc.paragraphs):
    if p.text.strip().startswith('Functional (partial / planned)'):
        idx_pl=i; break

if idx_pl is not None:
    planned=[
        'Search UX (C6): combined filters and consistent empty-state/page-X-of-Y indicators; unify error schema across endpoints.',
        'Preview UX: progress indicator, keyboard navigation, and better binary fallbacks.',
        'Avatar hardening: stricter MIME sniffing and size feedback; cache headers for thumbnails.',
    ]
    j=idx_pl+1
    for line in planned:
        if j < len(doc.paragraphs):
            doc.paragraphs[j].text=line
        else:
            doc.add_paragraph(line)
        j+=1

doc.save('2025_SOFT2412_Sprint_Report3_updated.docx')
print('rewrote functional sections for sprint 3')
