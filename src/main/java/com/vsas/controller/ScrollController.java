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

@RestController
@RequestMapping("/api/scrolls")
public class ScrollController {

    private final ScrollService scrollService;
    private final UserService userService;
    private final Path rootLocation = Paths.get("uploads");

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
            Path destinationFile = this.rootLocation.resolve(Paths.get(file.getOriginalFilename()))
                    .normalize().toAbsolutePath();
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

}
