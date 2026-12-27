package com.pickup.pickup;

import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(name = "chat_messages")
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long senderId;
    private Long recipientId;

    @Column(length = 64)
    private String clientId;

    @Column(length = 1000)
    private String text;

    private boolean delivered;

    private Boolean edited = false;
    private Boolean deleted = false;
    private Boolean seen = false;
    private Boolean hiddenBySender = false;

    private Long attachmentId;
    private String attachmentName;
    private String attachmentType;
    private Long attachmentSize;

    private LocalDateTime createdAt = LocalDateTime.now();

    public ChatMessage() {}

    public ChatMessage(Long senderId, Long recipientId, String clientId, String text, boolean delivered) {
        this.senderId = senderId;
        this.recipientId = recipientId;
        this.clientId = clientId;
        this.text = text;
        this.delivered = delivered;
    }

    public Long getId() { return id; }
    public Long getSenderId() { return senderId; }
    public Long getRecipientId() { return recipientId; }
    public String getClientId() { return clientId; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public boolean isDelivered() { return delivered; }
    public void setDelivered(boolean delivered) { this.delivered = delivered; }

    public boolean isEdited() { return Boolean.TRUE.equals(edited); }
    public void setEdited(boolean edited) { this.edited = edited; }

    public boolean isDeleted() { return Boolean.TRUE.equals(deleted); }
    public void setDeleted(boolean deleted) { this.deleted = deleted; }

    public void setSeen(boolean seen) { this.seen = seen; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public boolean isHiddenBySender() { return Boolean.TRUE.equals(hiddenBySender); }
    public void setHiddenBySender(boolean hiddenBySender) { this.hiddenBySender = hiddenBySender; }

    public Long getAttachmentId() { return attachmentId; }
    public String getAttachmentName() { return attachmentName; }
    public String getAttachmentType() { return attachmentType; }
    public Long getAttachmentSize() { return attachmentSize; }

    public void setAttachment(Long id, String name, String type, long size) {
        this.attachmentId = id;
        this.attachmentName = name;
        this.attachmentType = type;
        this.attachmentSize = size;
    }

    public void clearAttachment() {
        this.attachmentId = null;
        this.attachmentName = null;
        this.attachmentType = null;
        this.attachmentSize = null;
    }
}