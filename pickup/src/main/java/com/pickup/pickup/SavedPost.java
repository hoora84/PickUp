package com.pickup.pickup;

import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(name = "saved_posts")
public class SavedPost {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    private Long postId;
    private LocalDateTime createdAt = LocalDateTime.now();

    public SavedPost() {}

    public SavedPost(Long userId, Long postId) {
        this.userId = userId;
        this.postId = postId;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getPostId() { return postId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}