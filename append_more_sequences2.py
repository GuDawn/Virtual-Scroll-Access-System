from docx import Document
from docx.oxml.ns import qn

path='Sprint3_CI_Mermaid_updated.docx'
doc=Document(path)

def add_block(caption, code):
    doc.add_paragraph(caption)
    p = doc.add_paragraph()
    run = p.add_run(code)
    run.font.name = 'Courier New'
    try:
        run._element.rPr.rFonts.set(qn('w:eastAsia'), 'Courier New')
    except Exception:
        pass

blocks = [
    ("Caption: Sequence — US‑C4 In‑place Download", """`mermaid
sequenceDiagram
  participant M as Member
  participant SC as ScrollController
  participant SS as ScrollService
  participant R as ScrollRepository
  M->>SC: GET /api/scrolls/{id}/download
  SC->>SS: getScrollAndIncrement(id)
  SS->>R: findById(id)
  SS->>R: save(downloadCount++)
  SC-->>M: 200 OK (Blob stream, no navigation)
`"""),
    ("Caption: Sequence — US‑A6 Admin Manage Users — Delete User", """`mermaid
sequenceDiagram
  participant A as Admin
  participant UC as UserController
  participant US as UserService
  participant UR as UserRepository
  A->>UC: DELETE /api/users/{id}
  UC->>US: deleteUser(id)
  US->>UR: deleteById(id)
  UC-->>A: 204 No Content
`"""),
    ("Caption: Sequence — US‑A5 Per‑scroll Stats — Admin View", """`mermaid
sequenceDiagram
  participant A as Admin
  participant SC as ScrollController
  participant SS as ScrollService
  participant SR as ScrollRepository
  A->>SC: GET /api/scrolls/admin/stats
  SC->>SS: getScrollStats()
  SS->>SR: findAll()
  SC-->>A: 200 OK (JSON stats)
`"""),
    ("Caption: Sequence — US‑A4 Profile — Update", """`mermaid
sequenceDiagram
  participant U as User
  participant UC as UserController
  participant US as UserService
  participant UR as UserRepository
  U->>UC: PUT /api/users/{id} (UserDto)
  UC->>US: updateUserProfile(id,dto)
  US->>UR: save(updatedUser)
  UC-->>U: 200 OK
`"""),
    ("Caption: Sequence — US‑A4 Profile — Change Password", """`mermaid
sequenceDiagram
  participant U as User
  participant UC as UserController
  participant US as UserService
  participant UR as UserRepository
  U->>UC: POST /api/users/{id}/password (old,new)
  UC->>US: changePassword(id,old,new)
  US->>UR: save(encodedPassword)
  UC-->>U: 204 No Content
`"""),
    ("Caption: Sequence — US‑B2 Edit Scroll Metadata — Owner‑only", """`mermaid
sequenceDiagram
  participant O as Owner
  participant SC as ScrollController
  participant SS as ScrollService
  participant SR as ScrollRepository
  O->>SC: PUT /api/scrolls/{id}?newName=&requestingUserId=
  SC->>SS: updateScroll(id,newName,requestingUserId)
  SS->>SR: findById(id)
  SS->>SR: save(updated)
  SC-->>O: 200 OK
`"""),
    ("Caption: Sequence — US‑B3 Delete Scroll — Owner/Admin", """`mermaid
sequenceDiagram
  participant U as Member/Admin
  participant SC as ScrollController
  participant SS as ScrollService
  participant SR as ScrollRepository
  U->>SC: DELETE /api/scrolls/{id}?requestingUserId=
  SC->>SS: deleteScroll(id,requestingUserId)
  SS->>SR: findById(id)
  SS->>SR: delete(entity)
  SC-->>U: 204 No Content
`"""),
]

for cap, code in blocks:
    add_block(cap, code)

doc.save(path)
print('updated', path)
