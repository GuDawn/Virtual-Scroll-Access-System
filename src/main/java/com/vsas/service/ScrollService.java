package com.vsas.service;

import com.vsas.constants.UserType;
import com.vsas.entity.Scroll;
import com.vsas.entity.User;
import com.vsas.exception.ResourceNotFoundException;
import com.vsas.repository.ScrollRepository;
import com.vsas.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.stream.Collectors; 
import java.time.LocalDateTime;
import java.util.Optional;

import java.util.List;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Service
public class ScrollService {

    private final ScrollRepository scrollRepository;
    private final UserRepository userRepository;

    @Autowired
    public ScrollService(ScrollRepository scrollRepository, UserRepository userRepository) {
        this.scrollRepository = scrollRepository;
        this.userRepository = userRepository;
    }

    public Scroll addScroll(String name, String filePath, Long uploaderId) {
        User uploader = userRepository.findById(uploaderId)
                .orElseThrow(() -> new ResourceNotFoundException("Uploader not found with id: " + uploaderId));

        if (UserType.GUEST.equals(uploader.getUserType())) {
            throw new SecurityException("Guest users cannot upload scrolls.");
        }

        Scroll scroll = new Scroll();
        scroll.setName(name);
        scroll.setFilePath(filePath);
        scroll.setUploader(uploader);
        scroll.setUploadDate(LocalDateTime.now());

        return scrollRepository.save(scroll);
    }

    public void deleteScroll(Long scrollId, Long requestingUserId) {
        Scroll scroll = scrollRepository.findById(scrollId)
                .orElseThrow(() -> new ResourceNotFoundException("Scroll not found with id: " + scrollId));

        User requestingUser = userRepository.findById(requestingUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Requesting user not found with id: " + requestingUserId));

        if (!scroll.getUploader().getId().equals(requestingUserId) && !UserType.ADMIN.equals(requestingUser.getUserType())) {
            throw new SecurityException("User does not have permission to delete this scroll.");
        }

        scrollRepository.delete(scroll);
        // Optional: delete actual file
    }

    public Scroll updateScroll(Long scrollId, String newName, Long requestingUserId) {
        Scroll scroll = scrollRepository.findById(scrollId)
                .orElseThrow(() -> new ResourceNotFoundException("Scroll not found with id: " + scrollId));

        User requestingUser = userRepository.findById(requestingUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Requesting user not found with id: " + requestingUserId));
        
        if (UserType.GUEST.equals(requestingUser.getUserType())) {
            throw new SecurityException("Guest users cannot edit scrolls.");
        }

        if (!scroll.getUploader().getId().equals(requestingUserId)) {
            throw new SecurityException("User does not have permission to edit this scroll.");
        }

        scroll.setName(newName);
        return scrollRepository.save(scroll);
    }

    public Scroll getScrollAndIncrementDownload(Long scrollId) {
        Scroll scroll = scrollRepository.findById(scrollId)
                .orElseThrow(() -> new ResourceNotFoundException("Scroll not found with id: " + scrollId));
        
        scroll.setDownloadCount(scroll.getDownloadCount() + 1);
        return scrollRepository.save(scroll);
    }

    public Scroll getScrollById(Long scrollId) {
        return scrollRepository.findById(scrollId)
                .orElseThrow(() -> new ResourceNotFoundException("Scroll not found with id: " + scrollId));
    }

    public List<Scroll> searchScrollsByName(String name) {
        return scrollRepository.findByNameContainingIgnoreCase(name);
    }
   
    public List<Scroll> searchScrolls(String name,
                                    Long uploaderId,
                                    Long scrollId,
                                    LocalDate start
                                    ) {
        
        String nameParam = (name == null || name.trim().isEmpty()) ? null : name.trim();

        LocalDateTime startDT = (start == null) ? null : start.atStartOfDay();
        

        return scrollRepository.search(nameParam, uploaderId, scrollId, startDT);
    }


    public List<Scroll> getAllScrolls() {
        return scrollRepository.findAll();
    }
    
    public List<Scroll> getAllScrollsForUser() {
        return scrollRepository.findAll();
    }

    public Page<Scroll> getAllScrollsPage(Pageable pageable) {
        return scrollRepository.findAll(pageable);
    }

    public java.util.List<java.util.Map<String, Object>> getScrollStats() {
        java.util.List<Scroll> all = getAllScrolls();
        java.util.List<java.util.Map<String, Object>> out = new java.util.ArrayList<>();

        for (Scroll s : all) {
            java.util.Map<String, Object> row = new java.util.HashMap<>();
            row.put("scrollId", s.getId());
            row.put("name", s.getName());
            row.put("downloadCount", s.getDownloadCount());
            row.put("uploadDate", s.getUploadDate());

            User uploader = s.getUploader();
            if (uploader != null) {
                row.put("uploaderId", uploader.getId());
                row.put("uploaderName", uploader.getUsername());
            } else {
                row.put("uploaderId", null);
                row.put("uploaderName", null);
            }

            row.put("uploadCount", 1);

            out.add(row);
        }
        return out;
    }

    public Page<Scroll> searchScrollsPage(String name,
                                          Long uploaderId,
                                          Long scrollId,
                                          LocalDate start,
                                          Pageable pageable) {
        String nameParam = (name == null || name.trim().isEmpty()) ? null : name.trim();
        LocalDateTime startDT = (start == null) ? null : start.atStartOfDay();
        return scrollRepository.searchPaged(nameParam, uploaderId, scrollId, startDT, pageable);
    }

    /**
     * Returns text content of a scroll file. Owner-only for editing workflow.
     */
    public String readTextContent(Long scrollId, Long requestingUserId) {
        Scroll scroll = scrollRepository.findById(scrollId)
                .orElseThrow(() -> new ResourceNotFoundException("Scroll not found with id: " + scrollId));
        User requester = userRepository.findById(requestingUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Requesting user not found with id: " + requestingUserId));
        if (!scroll.getUploader().getId().equals(requestingUserId)) {
            throw new SecurityException("User does not have permission to read content of this scroll.");
        }
        java.nio.file.Path file = java.nio.file.Paths.get(scroll.getFilePath());
        if (!isTextual(file)) {
            throw new UnsupportedOperationException("Not a textual file");
        }
        try {
            return java.nio.file.Files.readString(file);
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Replaces text content of a scroll file (owner-only). Limits to ~1MB.
     */
    public void replaceTextContent(Long scrollId, String text, Long requestingUserId) {
        Scroll scroll = scrollRepository.findById(scrollId)
                .orElseThrow(() -> new ResourceNotFoundException("Scroll not found with id: " + scrollId));
        User requester = userRepository.findById(requestingUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Requesting user not found with id: " + requestingUserId));
        if (UserType.GUEST.equals(requester.getUserType())) {
            throw new SecurityException("Guest users cannot edit scrolls.");
        }
        if (!scroll.getUploader().getId().equals(requestingUserId)) {
            throw new SecurityException("User does not have permission to edit this scroll.");
        }
        java.nio.file.Path file = java.nio.file.Paths.get(scroll.getFilePath());
        if (!isTextual(file)) {
            throw new UnsupportedOperationException("Not a textual file");
        }
        byte[] bytes = text == null ? new byte[0] : text.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        if (bytes.length > 1_048_576) { // 1MB
            throw new IllegalArgumentException("Content too large");
        }
        try {
            java.nio.file.Files.writeString(file, text == null ? "" : text, java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
    }

    private boolean isTextual(java.nio.file.Path path) {
        try {
            String ct = java.nio.file.Files.probeContentType(path);
            if (ct != null) {
                if (ct.startsWith("text/")) return true;
                if (ct.equalsIgnoreCase("application/json") ||
                        ct.equalsIgnoreCase("application/javascript") ||
                        ct.equalsIgnoreCase("application/xml") ||
                        ct.equalsIgnoreCase("application/yaml") ||
                        ct.equalsIgnoreCase("application/x-yaml")) return true;
            }
        } catch (java.io.IOException ignore) {}
        String fn = path.getFileName().toString().toLowerCase();
        String[] exts = {".txt",".md",".markdown",".json",".yaml",".yml",".xml",".csv",".js",".ts",".java",".py",".css",".html",".htm"};
        for (String e : exts) if (fn.endsWith(e)) return true;
        return false;
    }
}
