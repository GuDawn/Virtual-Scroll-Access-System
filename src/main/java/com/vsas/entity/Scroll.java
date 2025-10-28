package com.vsas.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "scrolls")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Scroll {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String name;

    private String filePath;

    @Column(nullable = false)
    private LocalDateTime uploadDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploader_id", nullable = false)
    private User uploader;

    private int downloadCount = 0;

    public Long getId()                                 { return id; }
    public void setId(Long id)                          { this.id = id; }
    public String getName()                             { return name; }
    public void setName(String name)                    { this.name = name; }
    public String getFilePath()                         { return filePath; }
    public void setFilePath(String filePath)            { this.filePath = filePath; }
    public LocalDateTime getUploadDate()                { return uploadDate; }
    public void setUploadDate(LocalDateTime uploadDate) { this.uploadDate = uploadDate; }

    @JsonIgnore
    public User getUploader()                           { return uploader; }
    public void setUploader(User uploader)              { this.uploader = uploader; }

    public Long getUploaderId() {
        return (uploader != null) ? uploader.getId() : null;
    }

    public int getDownloadCount()                       { return downloadCount; }
    public void setDownloadCount(int downloadCount)     { this.downloadCount = downloadCount; }
}
