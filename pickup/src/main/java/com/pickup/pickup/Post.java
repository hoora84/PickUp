package com.pickup.pickup;

import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(name = "posts")
public class Post {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long authorId;

    @Column(length = 100)
    private String title;

    @Column(length = 1000)
    private String text;

    @Column(length = 30)
    private String topic;

    private Long imageId;

    private LocalDateTime createdAt = LocalDateTime.now();

    public Post() {}

    public Post(Long authorId, String title, String text, String topic, Long imageId) {
        this.authorId = authorId;
        this.title = title;
        this.text = text;
        this.topic = topic;
        this.imageId = imageId;
    }

    public Long getId() { return id; }
    public Long getAuthorId() { return authorId; }
    public String getTitle() { return title; }
    public String getText() { return text; }
    public String getTopic() { return topic; }
    public Long getImageId() { return imageId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}