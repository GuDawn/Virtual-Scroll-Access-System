from docx import Document
from docx.enum.text import WD_BREAK

DOC = '2025_SOFT2412_Sprint_Report3.docx'
doc = Document(DOC)

# Helpers

def para_text(p):
    return p.text.strip()

def clear_para(p):
    for r in p.runs:
        r.text = ''

# Remove stale Sprint 2 sequence bullets
stale_prefixes = [
    'Sequence (US-C4', 'Sequence (US‑C4',
    'Sequence (US-A6', 'Sequence (US‑A6',
    'Sequence (US-A5', 'Sequence (US‑A5',
    'Sequence (US-A4', 'Sequence (US‑A4',
    'Sequence (US-B2', 'Sequence (US‑B2',
    'Sequence (US-B3', 'Sequence (US‑B3',
]

# Also remove inlined backticked mermaid lines we previously inserted incorrectly
inline_backticks = ['mermaid', '`mermaid']

# Collect indices to remove
to_remove = []
for i, p in enumerate(doc.paragraphs):
    t = para_text(p)
    if any(t.startswith(s) for s in stale_prefixes):
        to_remove.append(i)
    if any(t.startswith(s) for s in inline_backticks):
        to_remove.append(i)

# Remove in reverse order
for i in reversed(to_remove):
    p = doc.paragraphs[i]
    p._element.getparent().remove(p._element)

# Find the anchor paragraph 'Sequence Diagrams:'; if not present, create near 4.3 section
anchor_idx = None
for i, p in enumerate(doc.paragraphs):
    if para_text(p).startswith('Sequence Diagrams'):
        anchor_idx = i
        break

if anchor_idx is None:
    # try to insert after 'Class Diagram — Sprint 3' if exists
    for i, p in enumerate(doc.paragraphs):
        if 'Class Diagram' in para_text(p):
            anchor_idx = i+1
            break

if anchor_idx is None:
    # fallback: append
    anchor_idx = len(doc.paragraphs)-1

# Build Sprint 3 sequence blocks
blocks = [
    ('US-A7 Avatar upload & display', [
        'sequenceDiagram',
        '  participant U as User',
        '  participant UC as UserController',
        '  participant US as UserService',
        '  U->>UC: POST /api/users/{id}/photo (JPEG/PNG ≤2MB)',
        '  UC->>US: save profilePhotoPath',
        '  UC-->>U: 200 OK',
        '  U->>UC: GET /api/users/{id}/photo',
        '  UC-->>U: 200 inline image',
    ]),
    ('US-B4 Paginated scroll browsing and search', [
        'sequenceDiagram',
        '  participant U as User',
        '  participant SC as ScrollController',
        '  participant SS as ScrollService',
        '  U->>SC: GET /api/scrolls/page?page=N&size=S',
        '  SC->>SS: getAllScrollsPage(Pageable)',
        '  SS-->>SC: Page<Scroll>',
        '  SC-->>U: 200 JSON (content,totalElements,page,size)',
        '  U->>SC: GET /api/scrolls/searchPage?...&page=N&size=S',
        '  SC->>SS: searchScrollsPage(filters, Pageable)',
        '  SS-->>SC: Page<Scroll>',
        '  SC-->>U: 200 JSON',
    ]),
    ('US-C5 Inline preview on list view', [
        'sequenceDiagram',
        '  participant U as User',
        '  participant SC as ScrollController',
        '  participant SS as ScrollService',
        '  U->>SC: GET /api/scrolls/{id}/preview',
        '  SC->>SS: getScrollById(id)',
        '  SC-->>U: 200 inline stream (no count increment)',
    ]),
    ('US-A8 Admin users management (type-toggle/delete)', [
        'sequenceDiagram',
        '  participant A as Admin',
        '  participant UC as UserController',
        '  participant US as UserService',
        '  A->>UC: PATCH /api/users/{id}/type?userType=ADMIN|GENERAL',
        '  UC->>US: updateUserType(id,type)',
        '  UC-->>A: 200 UserDto',
        '  A->>UC: DELETE /api/users/{id}',
        '  UC->>US: deleteUser(id)',
        '  UC-->>A: 204 No Content',
    ]),
    ('US-C6 Search UX consistency and feedback', [
        'sequenceDiagram',
        '  participant U as User',
        '  participant SC as ScrollController',
        '  U->>SC: GET /api/scrolls/searchPage?filters&page=N&size=S',
        '  SC-->>U: 200 Page JSON',
        '  Note right of U: UI shows page X/Y, empty state, and validation errors',
    ]),
]

# Ensure an anchor line exists
if not para_text(doc.paragraphs[anchor_idx]).startswith('Sequence Diagrams'):
    doc.paragraphs[anchor_idx].add_run('Sequence Diagrams:')

insert_at = anchor_idx + 1
for title, lines in blocks:
    p_title = doc.paragraphs[insert_at] if insert_at < len(doc.paragraphs) else doc.add_paragraph('')
    clear_para(p_title)
    p_title.add_run(title)
    insert_at += 1
    # code block paragraph
    p_code = doc.paragraphs[insert_at] if insert_at < len(doc.paragraphs) else doc.add_paragraph('')
    clear_para(p_code)
    # add `mermaid with proper line breaks
    p_code.add_run('`mermaid')
    p_code.runs[-1].add_break(WD_BREAK.LINE)
    for line in lines:
        run = p_code.add_run(line)
        run.add_break(WD_BREAK.LINE)
    p_code.add_run('`')
    insert_at += 1

# Global textual cleanups from Sprint 2 -> Sprint 3 in obvious leftover narratives
replacements = {
    'Sprint 2 Planning snapshot': 'Sprint 3 Planning snapshot',
    'Plan breakdown (selected backlog to Sprint 2)': 'Plan breakdown (selected backlog to Sprint 3)',
    'Delivered scope: US-C4 (in-place download), US-A4 (view/update profile), US-A5 (per-scroll stats), US-A6 (admin user management), US-B2 (edit metadata), US-B3 (delete my scroll).':
      'Delivered scope: US-A7 (avatar), US-B4 (pagination), US-C5 (inline preview), US-A8 (type-toggle/delete), US-C6 (search feedback).',
    'Stories: US-A4 (5), US-A5 (5), US-A6 (5), US-B2 (3), US-B3 (3), US-C4 (5) = 26 SP':
      'Stories: US-A7 (5), US-B4 (5), US-C5 (5), US-A8 (3), US-C6 (3) = 21 SP',
    'CI Pipeline — Sprint 2 Quality Gate': 'CI Pipeline — Sprint 3 Quality Gate',
}
for p in doc.paragraphs:
    t = p.text
    for a,b in replacements.items():
        if a in t:
            p.text = t.replace(a,b)

# Update generic leftover references "Sprint 2" -> "Sprint 3" for lines that clearly are sprint headings or evidence captions
for p in doc.paragraphs:
    t = p.text
    if 'Sprint 2' in t and any(key in t for key in ['Sprint', 'Evidence', 'Planning', 'Goal', 'Snapshot', 'scope', 'CI Pipeline']):
        p.text = t.replace('Sprint 2', 'Sprint 3')

# Update issue links paragraphs
for p in doc.paragraphs:
    if p.text.strip().startswith('Issue links:'):
        p.text = 'Issue links: US-A7, US-B4, US-C5, US-A8, US-C6 moved to Done with commit/PR references.'

# Update changes due to evolving requirements
for p in doc.paragraphs:
    if 'Must-have:' in p.text:
        p.text = 'Must-have: avatar upload/display (A7), pagination (B4), inline preview (C5), admin type-toggle/delete (A8), search UX feedback (C6), strong password validation and duplicate ID conflict surfacing.'

# Save
doc.save(DOC)
print('rewrote sequence section for Sprint 3')
