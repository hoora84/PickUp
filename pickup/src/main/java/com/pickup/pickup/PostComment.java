package com.pickup.pickup;

import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(name = "post_comments")
public class PostComment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long postId;
    private Long userId;

    @Column(length = 300)
    private String text;

    private LocalDateTime createdAt = LocalDateTime.now();

    public PostComment() {}

    public PostComment(Long postId, Long userId, String text) {
        this.postId = postId;
        this.userId = userId;
        this.text = text;
    }

    public Long getId() { return id; }
    public Long getPostId() { return postId; }
    public Long getUserId() { return userId; }
    public String getText() { return text; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}