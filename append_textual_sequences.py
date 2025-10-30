from docx import Document

path='Sprint3_CI_Mermaid_updated.docx'
doc=Document(path)

pairs = [
  ('Sequence (US‑C4 In‑place Download)',
   'Member → GET /api/scrolls/{id}/download → ScrollController → ScrollService.getScrollAndIncrement(..) → ScrollRepository.findById(..) → ScrollRepository.save(..) → 200 OK (Blob stream, no navigation)'),
  ('Sequence (US‑A6 Admin Manage Users — Delete User)',
   'Admin → DELETE /api/users/{id} → UserController → UserService.deleteUser(..) → UserRepository.deleteById(..) → 204 No Content'),
  ('Sequence (US‑A5 Per‑scroll Stats — Admin View)',
   'Admin → GET /api/scrolls/admin/stats → ScrollController → ScrollService.getScrollStats(..) → ScrollRepository.findAll(..) → 200 OK'),
  ('Sequence (US‑A4 Profile — Update)',
   'User → PUT /api/users/{id} → UserController → UserService.updateUserProfile(..) → UserRepository.save(..) → 200 OK'),
  ('Sequence (US‑A4 Profile — Change Password)',
   'User → POST /api/users/{id}/password → UserController → UserService.changePassword(..) → UserRepository.save(..) → 204 No Content'),
  ('Sequence (US‑B2 Edit Scroll Metadata — Owner‑only)',
   'Member → PUT /api/scrolls/{id}?newName=&requestingUserId= → ScrollController → ScrollService.updateScroll(..) → ScrollRepository.findById(..) → ScrollRepository.save(..) → 200 OK'),
  ('Sequence (US‑B3 Delete Scroll — Owner/Admin)',
   'Member/Admin → DELETE /api/scrolls/{id}?requestingUserId= → ScrollController → ScrollService.deleteScroll(..) → ScrollRepository.findById(..) → ScrollRepository.delete(..) → 204 No Content')
]

for cap, txt in pairs:
    doc.add_paragraph(cap)
    doc.add_paragraph(txt)

doc.save(path)
print('appended textual sequences to', path)
