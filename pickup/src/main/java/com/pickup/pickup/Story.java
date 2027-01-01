package com.pickup.pickup;

import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(name = "stories")
public class Story {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 200)
    private String caption;

    private Long authorId;
    private String fileName;
    private String contentType;
    private LocalDateTime createdAt = LocalDateTime.now();

    public Story() {}

    public Story(Long authorId, String fileName, String contentType, String caption) {
        this.authorId = authorId;
        this.fileName = fileName;
        this.contentType = contentType;
        this.caption = caption;
    }

    public Long getId() { return id; }
    public Long getAuthorId() { return authorId; }
    public String getFileName() { return fileName; }
    public String getContentType() { return contentType; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getCaption() { return caption; }
}