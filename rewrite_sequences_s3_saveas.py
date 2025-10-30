from docx import Document
from docx.enum.text import WD_BREAK

src='2025_SOFT2412_Sprint_Report3.docx'
out='2025_SOFT2412_Sprint_Report3_updated.docx'
doc=Document(src)

def T(p):
    return p.text.strip()

def clear(p):
    for r in p.runs:
        r.text=''

stale=['Sequence (US-C4','Sequence (US‑C4','Sequence (US-A6','Sequence (US‑A6','Sequence (US-A5','Sequence (US‑A5','Sequence (US-A4','Sequence (US‑A4','Sequence (US-B2','Sequence (US‑B2','Sequence (US-B3','Sequence (US‑B3']
rm=[]
for i,p in enumerate(doc.paragraphs):
    t=T(p)
    if any(t.startswith(s) for s in stale):
        rm.append(i)
    if t.startswith('mermaid') or t.startswith('`mermaid'):
        rm.append(i)
for i in reversed(rm):
    q=doc.paragraphs[i]
    q._element.getparent().remove(q._element)

anchor=None
for i,p in enumerate(doc.paragraphs):
    if T(p).startswith('Sequence Diagrams'):
        anchor=i; break
if anchor is None:
    for i,p in enumerate(doc.paragraphs):
        if 'Class Diagram' in T(p):
            anchor=i+1; break
if anchor is None:
    anchor=len(doc.paragraphs)-1

if not T(doc.paragraphs[anchor]).startswith('Sequence Diagrams'):
    doc.paragraphs[anchor].add_run('Sequence Diagrams:')

insert_at=anchor+1

def add_block(title, lines):
    global insert_at
    p=doc.paragraphs[insert_at] if insert_at < len(doc.paragraphs) else doc.add_paragraph('')
    clear(p); p.add_run(title); insert_at+=1
    c=doc.paragraphs[insert_at] if insert_at < len(doc.paragraphs) else doc.add_paragraph('')
    clear(c); c.add_run('`mermaid').add_break(WD_BREAK.LINE)
    for ln in lines:
        c.add_run(ln).add_break(WD_BREAK.LINE)
    c.add_run('`'); insert_at+=1

add_block('US-A7 Avatar upload & display',[
 'sequenceDiagram',
 '  participant U as User',
 '  participant UC as UserController',
 '  participant US as UserService',
 '  U->>UC: POST /api/users/{id}/photo (JPEG/PNG ≤2MB)',
 '  UC->>US: save profilePhotoPath',
 '  UC-->>U: 200 OK',
 '  U->>UC: GET /api/users/{id}/photo',
 '  UC-->>U: 200 inline image',
])

add_block('US-B4 Paginated scroll browsing and search',[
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
])

add_block('US-C5 Inline preview on list view',[
 'sequenceDiagram',
 '  participant U as User',
 '  participant SC as ScrollController',
 '  participant SS as ScrollService',
 '  U->>SC: GET /api/scrolls/{id}/preview',
 '  SC->>SS: getScrollById(id)',
 '  SC-->>U: 200 inline stream (no count increment)',
])

add_block('US-A8 Admin users management (type-toggle/delete)',[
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
])

add_block('US-C6 Search UX consistency and feedback',[
 'sequenceDiagram',
 '  participant U as User',
 '  participant SC as ScrollController',
 '  U->>SC: GET /api/scrolls/searchPage?filters&page=N&size=S',
 '  SC-->>U: 200 Page JSON',
 '  Note right of U: UI shows page X/Y, empty state, and validation errors',
])

# Cleanups
repl=[
 ('Plan breakdown (selected backlog to Sprint 2)','Plan breakdown (selected backlog to Sprint 3)'),
 ('Sprint 2 Planning snapshot','Sprint 3 Planning snapshot'),
 ('Delivered scope: US-C4 (in-place download), US-A4 (view/update profile), US-A5 (per-scroll stats), US-A6 (admin user management), US-B2 (edit metadata), US-B3 (delete my scroll).',
  'Delivered scope: US-A7 (avatar), US-B4 (pagination), US-C5 (inline preview), US-A8 (type-toggle/delete), US-C6 (search feedback).'),
 ('Stories: US-A4 (5), US-A5 (5), US-A6 (5), US-B2 (3), US-B3 (3), US-C4 (5) = 26 SP',
  'Stories: US-A7 (5), US-B4 (5), US-C5 (5), US-A8 (3), US-C6 (3) = 21 SP'),
 ('CI Pipeline — Sprint 2 Quality Gate','CI Pipeline — Sprint 3 Quality Gate'),
]
for p in doc.paragraphs:
    for a,b in repl:
        if a in p.text:
            p.text=p.text.replace(a,b)

for p in doc.paragraphs:
    if 'Issue links:' in p.text:
        p.text='Issue links: US-A7, US-B4, US-C5, US-A8, US-C6 moved to Done with commit/PR references.'

for p in doc.paragraphs:
    if 'Must-have:' in p.text:
        p.text='Must-have: avatar upload/display (A7), pagination (B4), inline preview (C5), admin type-toggle/delete (A8), search UX feedback (C6), strong password validation and duplicate ID conflict surfacing.'

for p in doc.paragraphs:
    t=p.text
    if 'Sprint 2' in t and any(key in t for key in ['Sprint','Evidence','Planning','Goal','Snapshot','scope','CI Pipeline']):
        p.text=t.replace('Sprint 2','Sprint 3')

# Save
doc.save(out)
print('wrote', out)
