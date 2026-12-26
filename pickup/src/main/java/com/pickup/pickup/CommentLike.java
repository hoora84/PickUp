package com.pickup.pickup;

import jakarta.persistence.*;

@Entity
@Table(name = "comment_likes")
public class CommentLike {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long commentId;
    private Long userId;

    public CommentLike() {}

    public CommentLike(Long commentId, Long userId) {
        this.commentId = commentId;
        this.userId = userId;
    }

    public Long getId() { return id; }
    public Long getCommentId() { return commentId; }
    public Long getUserId() { return userId; }
}