package com.pickup.pickup;

import jakarta.persistence.*;

@Entity
@Table(name = "queued_messages")
public class QueuedMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long senderId;
    private Long recipientId;

    @Column(length = 1000)
    private String text;

    public QueuedMessage() {}

    public QueuedMessage(Long senderId, Long recipientId, String text) {
        this.senderId = senderId;
        this.recipientId = recipientId;
        this.text = text;
    }

    public Long getId() { return id; }
    public Long getSenderId() { return senderId; }
    public Long getRecipientId() { return recipientId; }
    public String getText() { return text; }
}