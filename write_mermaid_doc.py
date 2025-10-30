from docx import Document
from docx.shared import Pt
from docx.oxml.ns import qn

cap_and_codes = [
    ("Caption: Class Diagram — Sprint 3", """`mermaid
classDiagram
  class User {
    +Long id
    +String username
    +String password
    +String email
    +String fullName
    +String phone
    +String customIdKey
    +String profilePhotoPath
    +String userType
  }
  class Scroll {
    +Long id
    +String name
    +Long uploaderId
    +int downloadCount
    +Date uploadDate
    +String filePath
  }
  User \"1\" --> \"*\" Scroll : uploads
  UserService --> UserRepository
  ScrollService --> ScrollRepository
  UserController --> UserService
  ScrollController --> ScrollService
  CustomErrorController ..> WebMvcConfig : forwards /error
`"""),
    ("Caption: Sequence — US‑A7 Avatar Upload & Display", """`mermaid
sequenceDiagram
  participant U as User
  participant UC as UserController
  participant US as UserService
  %% Upload avatar
  U->>UC: POST /api/users/{id}/photo (JPEG/PNG <=2MB)
  UC->>US: save profilePhotoPath
  UC-->>U: 200 OK
  %% Display avatar
  U->>UC: GET /api/users/{id}/photo
  UC-->>U: 200 inline image (Content-Type)
`"""),
    ("Caption: Sequence — US‑B4 Pagination & Search", """`mermaid
sequenceDiagram
  participant U as User
  participant SC as ScrollController
  participant SS as ScrollService
  participant R as ScrollRepository
  %% Page listing
  U->>SC: GET /api/scrolls/page?page=N&size=S
  SC->>SS: getAllScrollsPage(Pageable)
  SS->>R: findAll(Pageable)
  SS-->>SC: Page<Scroll>
  SC-->>U: 200 JSON (content,totalElements,page,size)
  %% Filtered search with paging
  U->>SC: GET /api/scrolls/searchPage?name=&uploaderId=&scrollId=&start=&page=&size=
  SC->>SS: searchScrollsPage(filters, Pageable)
  SS->>R: searchPaged(name,uploaderId,scrollId,startOfDay,Pageable)
  SS-->>SC: Page<Scroll>
  SC-->>U: 200 JSON
`"""),
    ("Caption: Sequence — US‑C5 Inline Preview (no download increment)", """`mermaid
sequenceDiagram
  participant U as User
  participant SC as ScrollController
  participant SS as ScrollService
  participant FS as FileStorage
  U->>SC: GET /api/scrolls/{id}/preview
  SC->>SS: getScrollById(id)
  SS-->>SC: Scroll(filePath)
  SC->>FS: stream file inline
  SC-->>U: 200 OK (no download count increment)
`"""),
    ("Caption: Sequence — US‑A8 Admin Manage Users (List / Type‑Toggle / Delete / Create)", """`mermaid
sequenceDiagram
  participant A as Admin
  participant UC as UserController
  participant US as UserService
  %% List
  A->>UC: GET /api/users
  UC->>US: getAllUsers()
  UC-->>A: 200 [UserDto...]
  %% Type toggle
  A->>UC: PATCH /api/users/{id}/type?userType=ADMIN|GENERAL
  UC->>US: updateUserType(id,type)
  UC-->>A: 200 UserDto
  %% Delete
  A->>UC: DELETE /api/users/{id}
  UC->>US: deleteUser(id)
  UC-->>A: 204 No Content
  %% Create
  A->>UC: POST /api/users/admin/create?userType=ADMIN|GENERAL
  UC->>US: registerUser(dto) / updateUserType(...)
  UC-->>A: 201 Created (UserDto)
`"""),
    ("Caption: Sequence — Owner‑only Edit Scroll Metadata (Rename)", """`mermaid
sequenceDiagram
  participant O as Owner
  participant SC as ScrollController
  participant SS as ScrollService
  participant R as ScrollRepository
  Note over SC: owner-only; guests forbidden
  alt Owner
    O->>SC: PUT /api/scrolls/{id}?newName=&requestingUserId=
    SC->>SS: updateScroll(id,newName,requestingUserId)
    SS->>R: findById(id)
    SS->>R: save(updated)
    SC-->>O: 200 OK
  else Not owner
    SC-->>O: 403 Forbidden
  end
`"""),
    ("Caption: Sequence — US‑C6 Search UX Consistency & Feedback", """`mermaid
sequenceDiagram
  participant U as User
  participant SC as ScrollController
  U->>SC: GET /api/scrolls/searchPage?filters&page=N&size=S
  SC-->>U: 200 Page JSON (content,totalElements,page,size)
  Note right of U: UI shows page X/Y, keeps filters,\nempty state + validation error toasts
`"""),
    ("Caption: CI Pipeline — Sprint 3 Quality Gate", """`mermaid
flowchart TD
  A[Commit pushed] --> B[Jenkins build on master]
  B --> C[Gradle: test + Jacoco + Checkstyle/SpotBugs]
  C --> D{Coverage >= 95%?}
  D -- Yes --> E[Archive JUnit/Jacoco artifacts]
  D -- No --> F[Fail build]
  E --> G[Release anchor recorded (e.g., d9ddd26)]
`"""),
]

doc = Document()
doc.add_paragraph('4.3 CI (Continuous Integration) Tools and Structure Management')
doc.add_paragraph('Include visual representations of CI tools and structure management (e.g., class diagrams, sequence diagrams).')
doc.add_paragraph('High-level architecture')
for line in [
    '- Entities: User, Scroll',
    '- Repositories: UserRepository, ScrollRepository',
    '- Services: UserService, ScrollService',
    '- Controllers: UserController, ScrollController, CustomErrorController',
    '- Config: SecurityConfig, CustomUserDetailsService, WebMvcConfig, StartupConfig',
]:
    doc.add_paragraph(line)

for caption, code in cap_and_codes:
    doc.add_paragraph(caption)
    p = doc.add_paragraph()
    run = p.add_run(code)
    run.font.name = 'Courier New'
    try:
        run._element.rPr.rFonts.set(qn('w:eastAsia'), 'Courier New')
    except Exception:
        pass

out='Sprint3_CI_Mermaid.docx'
doc.save(out)
print('wrote', out)
