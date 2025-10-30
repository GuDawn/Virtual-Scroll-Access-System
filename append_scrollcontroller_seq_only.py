from docx import Document

path='Sprint3_CI_Mermaid_updated.docx'
doc=Document(path)

# Insert a concise section for ScrollController endpoints present in sequence diagrams only
p = doc.add_paragraph('ScrollController (key endpoints \u2192 service methods) — sequences only')

items = [
  'GET /api/scrolls/{id}/preview \u2192 ScrollService.getScrollById(..) \u2192 inline stream (no increment)',
  'GET /api/scrolls/{id}/download \u2192 ScrollService.getScrollAndIncrement(..)',
  'PUT /api/scrolls/{id}?newName=&requestingUserId= \u2192 ScrollService.updateScroll(..) (owner-only)',
  'DELETE /api/scrolls/{id}?requestingUserId= \u2192 ScrollService.deleteScroll(..) (owner/admin)',
  'GET /api/scrolls/page?page=&size= \u2192 ScrollService.getAllScrollsPage(..)',
  'GET /api/scrolls/searchPage?name=&uploaderId=&scrollId=&start=&page=&size= \u2192 ScrollService.searchScrollsPage(..)',
  'GET /api/scrolls/admin/stats \u2192 ScrollService.getScrollStats(..)'
]
for it in items:
    doc.add_paragraph(it)

# Optionally a short service responsibilities line
doc.add_paragraph('Service Responsibilities (from sequences): preview, download+increment, owner-only rename, owner/admin delete, paging & filtered search, admin stats.')

doc.save(path)
print('updated', path)
