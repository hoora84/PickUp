package com.pickup.pickup;

import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(name = "follow_requests")
public class FollowRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long senderId;
    private Long targetId;
    private LocalDateTime createdAt = LocalDateTime.now();

    public FollowRequest() {}

    public FollowRequest(Long senderId, Long targetId) {
        this.senderId = senderId;
        this.targetId = targetId;
    }

    public Long getId() { return id; }
    public Long getSenderId() { return senderId; }
    public Long getTargetId() { return targetId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
}