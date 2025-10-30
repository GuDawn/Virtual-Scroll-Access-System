package com.vsas.controller;

import com.vsas.constants.UserType;
import com.vsas.entity.Scroll;
import com.vsas.entity.User;
import com.vsas.service.ScrollService;
import com.vsas.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;

import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;

@RestController
@RequestMapping("/api/scrolls")
public class ScrollController {

    private final ScrollService scrollService;
    private final UserService userService;
    private final Path rootLocation = Paths.get("uploads/scrolls");

    @Autowired
    public ScrollController(ScrollService scrollService, UserService userService) {
        this.scrollService = scrollService;
        this.userService = userService;
    }

    @PostMapping
    public ResponseEntity<?> uploadScroll(@RequestParam("file") MultipartFile file,
                                          @RequestParam("name") String name,
                                          @RequestParam("uploaderId") Long uploaderId,
                                          Authentication authentication) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body("File is empty");
        }

        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        
        try {
            Files.createDirectories(this.rootLocation);

            // Basic sanitization and unique name
            String original = file.getOriginalFilename();
            String ext = "";
            if (original != null) {
                int idx = original.lastIndexOf('.');
                if (idx >= 0) ext = original.substring(idx);
            }
            String safeName = java.util.UUID.randomUUID().toString().replace("-", "") + ext;
            Path destinationFile = this.rootLocation.resolve(Paths.get(safeName)).normalize().toAbsolutePath();
            Files.copy(file.getInputStream(), destinationFile);

            scrollService.addScroll(name, destinationFile.toString(), uploaderId);

            return ResponseEntity.status(HttpStatus.CREATED).build();
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to store file");
        }
    }

    @GetMapping("/search")
    public ResponseEntity<List<Scroll>> searchScrolls(
        @RequestParam(required = false) String name,
        @RequestParam(required = false) Long uploaderId,
        @RequestParam(required = false) Long scrollId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start


    ) {
        List<Scroll> results = scrollService.searchScrolls(name, uploaderId, scrollId, start);
        return ResponseEntity.ok(results);
    }

    @GetMapping("/searchPage")
    public ResponseEntity<Page<Scroll>> searchScrollsPage(
        @RequestParam(required = false) String name,
        @RequestParam(required = false) Long uploaderId,
        @RequestParam(required = false) Long scrollId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
        @PageableDefault(size = 10, sort = "uploadDate", direction = org.springframework.data.domain.Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(scrollService.searchScrollsPage(name, uploaderId, scrollId, start, pageable));
    }

    // Preview endpoint: does not increment download count
    @GetMapping("/{id}/preview")
    public ResponseEntity<Resource> previewScroll(@PathVariable Long id, Authentication authentication) {
        // Preview is allowed for any authenticated user including GUEST (per spec: guests can preview)
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Scroll scroll = scrollService.getScrollById(id);
        try {
            Path file = Paths.get(scroll.getFilePath());
            Resource resource = new UrlResource(file.toUri());
            if (resource.exists() && resource.isReadable()) {
                String contentType = Files.probeContentType(file);
                return ResponseEntity.ok()
                        .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                        .contentType(org.springframework.http.MediaType.parseMediaType(contentType != null ? contentType : "application/octet-stream"))
                        .body(resource);
            } else {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
            }
        } catch (MalformedURLException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        } catch (IOException io) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadScroll(@PathVariable Long id, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        
        String username = authentication.getName();
        Optional<User> user = userService.findByUsername(username);
        if (user.isPresent() && UserType.GUEST.equals(user.get().getUserType())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        
        Scroll scroll = scrollService.getScrollAndIncrementDownload(id);
        try {
            Path file = Paths.get(scroll.getFilePath());
            Resource resource = new UrlResource(file.toUri());
            if (resource.exists() || resource.isReadable()) {
                return ResponseEntity.ok()
                        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resource.getFilename() + "\"")
                        .body(resource);
            } else {
                throw new RuntimeException("Could not read the file!");
            }
        } catch (MalformedURLException e) {
            throw new RuntimeException("Error: " + e.getMessage());
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Scroll> updateScroll(@PathVariable Long id, 
                                               @RequestParam String newName, 
                                               @RequestParam Long requestingUserId,
                                               Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        
        Scroll updatedScroll = scrollService.updateScroll(id, newName, requestingUserId);
        return ResponseEntity.ok(updatedScroll);
    }
    
    @GetMapping
    public ResponseEntity<List<Scroll>> getAllScrolls() {
        List<Scroll> scrolls = scrollService.getAllScrolls();
        return ResponseEntity.ok(scrolls);
    }

    @GetMapping("/page")
    public ResponseEntity<Page<Scroll>> getAllScrollsPage(@PageableDefault(size = 10, sort = "uploadDate", direction = org.springframework.data.domain.Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(scrollService.getAllScrollsPage(pageable));
    }

    
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id,
                                    @RequestParam("requestingUserId") Long requestingUserId) {
        scrollService.deleteScroll(id, requestingUserId);
        return ResponseEntity.noContent().build();
    }
    
    @GetMapping("/admin/stats")
    public ResponseEntity<?> getAdminScrollStats(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        String currentUsername = authentication.getName();
        Optional<User> userOpt = userService.findByUsername(currentUsername);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        User currentUser = userOpt.get();
        if (currentUser.getUserType() != UserType.ADMIN) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        List<java.util.Map<String, Object>> stats = scrollService.getScrollStats();
        return ResponseEntity.ok(stats);
    }

    // Read textual content of a scroll (owner-only)
    @GetMapping("/{id}/content")
    public ResponseEntity<String> getScrollText(@PathVariable Long id, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        String username = authentication.getName();
        Optional<User> user = userService.findByUsername(username);
        if (user.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            String content = scrollService.readTextContent(id, user.get().getId());
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_TYPE, "text/plain; charset=UTF-8")
                    .body(content);
        } catch (UnsupportedOperationException e) {
            return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body("Not a textual file");
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        } catch (com.vsas.exception.ResourceNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    // Replace textual content of a scroll (owner-only)
    @PutMapping(value = "/{id}/content", consumes = "text/plain")
    public ResponseEntity<Void> putScrollText(@PathVariable Long id,
                                              @org.springframework.web.bind.annotation.RequestBody String body,
                                              Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        String username = authentication.getName();
        Optional<User> user = userService.findByUsername(username);
        if (user.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            scrollService.replaceTextContent(id, body, user.get().getId());
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).build();
        } catch (UnsupportedOperationException e) {
            return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).build();
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        } catch (com.vsas.exception.ResourceNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

}
