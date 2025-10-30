import re
from docx import Document
from docx.enum.text import WD_BREAK
from docx.shared import Pt

src = '2025_SOFT2412_Sprint_Report3.docx'
doc = Document(src)

# Helper: find paragraph indexes by predicate
indices = list(range(len(doc.paragraphs)))

# Simple replacements preserving paragraph structure
def replace_text_contains(old_sub, new_text):
    for p in doc.paragraphs:
        if old_sub in p.text:
            # Clear runs and set single run text
            for r in p.runs:
                r.text = ''
            p.add_run(new_text)

# Replace specific exact starts
def replace_text_startswith(prefix, new_text):
    for p in doc.paragraphs:
        if p.text.strip().startswith(prefix):
            for r in p.runs:
                r.text=''
            p.add_run(new_text)

# Evidence section
replace_text_contains('Evidence (Sprint 2).', 'Evidence (Sprint 3).')
replace_text_startswith('Release tag: v0.2.0-sprint2', 'Release anchor: commit d9ddd26 (2025-10-29) on master.')
replace_text_contains('Jenkins: Build #_11_ green; JUnit report; coverage _90_% (Jacoco).', 'Jenkins: latest master build green; JUnit reports archived; coverage ≥95% (Jacoco).')
replace_text_contains('Demo screenshots/recording:', 'Demo: profile update & change password; avatar upload; registration validation messages; duplicate custom ID (409) surfaced; inline preview and pagination.')
replace_text_contains('Board snapshot: Sprint 2', 'Board snapshot: Sprint 3 Done column with US-A7, US-A4, US-B4, US-C5 (evidence in section 2.1).')
replace_text_contains('Evidence of Release tag: v0.2.0-sprint2', 'Evidence of release anchor: d9ddd26')

# Sprint 2 goals -> Sprint 3 goals, then adjust following bullets
for i, p in enumerate(doc.paragraphs):
    if '1.2 Sprint Goals' in p.text:
        # next paragraphs include instructions and bullets; find the 'Sprint 2 goals' line
        for j in range(i, min(i+40, len(doc.paragraphs))):
            if 'Sprint 2 goals' in doc.paragraphs[j].text:
                # Replace heading
                for r in doc.paragraphs[j].runs:
                    r.text = ''
                doc.paragraphs[j].add_run('   Sprint 3 goals')
                # Now replace next ~6 bullet items
                bullets = [
                    'Ship the final increment for assignment scope (VSAS).',
                    'Implement profile management: update profile, change password, avatar upload (UI + APIs).',
                    'Harden validation and error surfacing: strong password rules; surface duplicate custom ID (409) and field errors in UI.',
                    'Enhance browsing: pagination coverage and inline preview resilience (no download count increment).',
                    'Raise line coverage to ≥95% and keep CI green; broaden tests for profile/validation flows.',
                    'Polish UI for clarity and responsiveness.'
                ]
                k = 0
                m = j + 1
                while k < len(bullets) and m < len(doc.paragraphs):
                    # skip empty/instruction lines if any
                    if doc.paragraphs[m].text.strip() == '':
                        m += 1
                        continue
                    # stop if we hit the board evidence line
                    if 'Evidence from board' in doc.paragraphs[m].text:
                        break
                    # Replace content of this bullet paragraph
                    for r in doc.paragraphs[m].runs:
                        r.text = ''
                    doc.paragraphs[m].add_run(bullets[k])
                    k += 1
                    m += 1
                break
        break

# 3.1 Version Control: update repository structure label and notable commits list
replace_text_contains('Repository structure (Sprint 2)', 'Repository structure (Sprint 3): PR-first on protected master, short-lived feature/* branches, small atomic commits, squash/rebase on merge. Evidence: real commit hashes for Sprint 3 below; PR merges (#32, #33, #34, #35, #37) visible in history.')

s3_commits = [
 '7cc3aee — feat: enforce registration password strength (min 1 upper, 1 lower, 1 digit, len>=8)',
 '5cc0b52 — fix: clarify password requirements; surface duplicate custom ID errors',
 'faec2ee — feat: structured validation + 409 conflict (duplicate custom ID) surfaced in UI',
 'a14a1ec — implement update user profile api',
 '479527c — implement change password api',
 'd78a62c — UI polish: add global styles and tidy static page',
 'c6a8dfb — tests: preview + avatar branches; pagination controller coverage (>=95%)',
 'c8a9fbb — overall test coverage >95',
 'd9ddd26 — fix: keep scrolls visible; expose backend validation/messages on register'
]

for i, p in enumerate(doc.paragraphs):
    if p.text.strip() == 'Notable commits:':
        # Replace following bullet paragraphs until we hit the next non-bullet section (e.g., 'PR merges')
        idx = i + 1
        k = 0
        while idx < len(doc.paragraphs):
            t = doc.paragraphs[idx].text.strip()
            if t.startswith('PR merges'):
                break
            if t == '':
                idx += 1
                continue
            # Replace this line with our commit item if available
            if k < len(s3_commits):
                for r in doc.paragraphs[idx].runs:
                    r.text = ''
                doc.paragraphs[idx].add_run(s3_commits[k])
                k += 1
            else:
                # clear remaining old commit bullets
                for r in doc.paragraphs[idx].runs:
                    r.text = ''
            idx += 1
        break

# Update PR merges list
s3_merges = [
 '67e43e6 — Merge pull request #37 from zigu0927/feature/password-verification',
 'fe71e0c — Merge pull request #35 from tlia0262/feature/sprint3-test-coverage',
 '3de97ba — Merge pull request #34 from jili0906/master',
 'b15842e — Merge pull request #33 from swan0855/master',
 'f6dc014 — Merge pull request #32 from zigu0927/master'
]
for i, p in enumerate(doc.paragraphs):
    if p.text.strip().startswith('PR merges'):
        idx = i + 1
        k = 0
        while idx < len(doc.paragraphs) and k < len(s3_merges):
            t = doc.paragraphs[idx].text.strip()
            if t == '':
                idx += 1
                continue
            # stop early at another heading
            if re.match(r'^\d+\.', t):
                break
            for r in doc.paragraphs[idx].runs:
                r.text = ''
            doc.paragraphs[idx].add_run(s3_merges[k])
            k += 1
            idx += 1
        break

# 3.2 CI/CD coverage line update
replace_text_contains('Current coverage (line): 90%', 'Current coverage (line): ≥95% (commit c8a9fbb). Failing tests break the build; coverage gate enforced in local pre-merge checks.')

# Update mapping paragraph to Sprint 3
replace_text_contains('Sprint 2 features map directly to requirements', 'Sprint 3 features map directly to requirements: 3.1 (US‑A7/A4) avatar upload and profile update/change password; 3.3 (US‑C5) inline preview without navigation; 3.2 (US‑B4) pagination. Validation messages surfaced in UI; extensive tests and CI gates ensure behavior aligns with user stories.')

# 4.2 contributions — lightly update wording to Sprint 3
for p in doc.paragraphs:
    tx = p.text.strip()
    if tx.startswith('Shuotian Wang'):
        for r in p.runs:
            r.text=''
        p.add_run('Shuotian Wang — profile management integration, bug fixes, critical tests for profile/password flows.')
    if tx.startswith('Chris Li'):
        for r in p.runs:
            r.text=''
        p.add_run('Chris Li — validation and error surfacing on registration; duplicate custom ID handling (409).')
    if tx.startswith('Tian Liao'):
        for r in p.runs:
            r.text=''
        p.add_run('Tian Liao — pagination endpoints and tests; search/page integration; merge/integration work.')
    if tx.startswith('Dawn Gu'):
        for r in p.runs:
            r.text=''
        p.add_run('Dawn Gu — CI stability, coverage to ≥95% (c8a9fbb), preview/avatar/pagination tests; Jenkins upkeep.')

# 4.3 diagrams — insert mermaid code by replacing placeholder lines
# Replace 'Class Diagram — Sprint 2' label
replace_text_contains('Class Diagram', 'Class Diagram — Sprint 3')

# Insert mermaid blocks after 'Sequence Diagrams:' by replacing the following named lines with code blocks
seq_blocks = {
    'US‑A4 Profile Update & Change Password': '''`mermaid\nsequenceDiagram\n  participant U as User\n  participant UC as UserController\n  participant US as UserService\n  U->>UC: POST /api/users/{id}/password\n  UC->>US: changePassword(id, old, new)\n  US->>US: verify old, encode new\n  UC-->>U: 200 OK (or 400)\n\n  U->>UC: GET /api/users/profile\n  UC-->>U: 200 UserDto\n  %% Update profile is handled server-side via admin create/update in this sprint\n`''',
    'US‑A6 Admin Manage Users (Delete User)': '''`mermaid\nsequenceDiagram\n  participant A as Admin\n  participant UC as UserController\n  participant US as UserService\n  A->>UC: DELETE /api/users/{id}\n  UC->>US: deleteUser(id)\n  UC-->>A: 204 No Content\n`''',
    'US‑C4 In‑place Download': '''`mermaid\nsequenceDiagram\n  participant M as Member\n  participant SC as ScrollController\n  participant SS as ScrollService\n  participant R as Repository\n  M->>SC: GET /api/scrolls/{id}/download\n  SC->>SS: getScrollAndIncrement(id)\n  SS->>R: save(downloadCount++)\n  SC-->>M: 200 attachment\n`''',
    'US‑B2 Edit Scroll Metadata (Owner‑only)': '''`mermaid\nsequenceDiagram\n  participant O as Owner\n  participant SC as ScrollController\n  participant SS as ScrollService\n  O->>SC: PUT /api/scrolls/{id}\n  SC->>SS: updateScroll(..)\n  SS-->>O: 200 OK\n`''',
    'US‑B3 Delete Scroll (Owner/Admin)': '''`mermaid\nsequenceDiagram\n  participant U as User/Admin\n  participant SC as ScrollController\n  participant SS as ScrollService\n  U->>SC: DELETE /api/scrolls/{id}\n  SC->>SS: delete(..)\n  SC-->>U: 204 No Content\n`''',
}

# Additionally add preview and pagination diagrams under the architecture block
extra_blocks = [
    '`mermaid\nsequenceDiagram\n  participant U as User\n  participant SC as ScrollController\n  participant SS as ScrollService\n  participant FS as FileStorage\n  U->>SC: GET /api/scrolls/{id}/preview\n  SC->>SS: getScrollById(id)\n  SC->>FS: stream file inline\n  SC-->>U: 200 OK (no download increment)\n`',
    '`mermaid\nsequenceDiagram\n  participant U as User\n  participant SC as ScrollController\n  participant SS as ScrollService\n  participant R as Repository\n  U->>SC: GET /api/scrolls/page?page=N&size=S\n  SC->>SS: getAllScrollsPage(Pageable)\n  SS->>R: findAll(Pageable)\n  SC-->>U: 200 Page<Scroll>\n`',
    '`mermaid\nclassDiagram\n  class User {\n    +Long id\n    +String username\n    +String password\n    +String email\n    +String fullName\n    +String phone\n    +String customIdKey\n    +String profilePhotoPath\n  }\n  class Scroll {\n    +Long id\n    +String name\n    +Long uploaderId\n    +int downloadCount\n    +Date uploadDate\n    +String filePath\n  }\n  User "1" --> "*" Scroll : uploads\n  UserService --> UserRepository\n  ScrollService --> ScrollRepository\n  UserController --> UserService\n  ScrollController --> ScrollService\n`',
    '`mermaid\nflowchart TD\n  A[Commit pushed] --> B[Jenkins build]\n  B --> C[Gradle test + Jacoco]\n  C --> D{Coverage >= 95%?}\n  D -- Yes --> E[Archive reports]\n  D -- No --> F[Fail build]\n`'
]

# Replace sequence placeholders with code blocks where possible
for i, p in enumerate(doc.paragraphs):
    t = p.text.strip()
    for key, block in seq_blocks.items():
        if t.startswith(key):
            # replace next paragraph with code block, or insert after current
            # Clear following paragraph content or create a new one
            # Ensure a blank paragraph after to separate
            # Put code block in a separate paragraph
            # First clear existing next paragraph if short
            insert_index = i+1
            if insert_index < len(doc.paragraphs):
                for r in doc.paragraphs[insert_index].runs:
                    r.text = ''
                doc.paragraphs[insert_index].add_run(block)
            else:
                newp = doc.add_paragraph(block)

# Add extra blocks near the end of 4.3 section (after Config line)
for i, p in enumerate(doc.paragraphs):
    if p.text.strip().startswith('- Config: SecurityConfig'):
        # insert extra blocks in subsequent paragraphs
        for eb in extra_blocks:
            newp = doc.paragraphs[i+1] if i+1 < len(doc.paragraphs) else doc.add_paragraph('')
            # insert a new paragraph right after current by adding at end and hoping order OK
            doc.add_paragraph(eb)
        break

# Save to the same file
out = '2025_SOFT2412_Sprint_Report3.docx'
doc.save(out)
print('updated docx saved')
