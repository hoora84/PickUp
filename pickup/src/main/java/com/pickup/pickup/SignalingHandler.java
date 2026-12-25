package com.pickup.pickup;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.time.Duration;
import java.time.LocalDateTime;

@Component
public class SignalingHandler extends TextWebSocketHandler {

    private static final Pattern CID = Pattern.compile("[A-Za-z0-9-]{1,64}");

    private final Map<Long, WebSocketSession> sessions = new ConcurrentHashMap<>();

    private final ChatMessageRepository messageRepository;
    private final FollowRepository followRepository;
    private final AttachmentRepository attachmentRepository;

    public SignalingHandler(ChatMessageRepository messageRepository,
                            FollowRepository followRepository,
                            AttachmentRepository attachmentRepository) {
        this.messageRepository = messageRepository;
        this.followRepository = followRepository;
        this.attachmentRepository = attachmentRepository;
    }

    private boolean send(WebSocketSession session, String text) {
        if (session == null || !session.isOpen()) {
            return false;
        }
        try {
            synchronized (session) {
                session.sendMessage(new TextMessage(text));
            }
            return true;
        } catch (IOException e) {
            return false;
        }
    }


    // People can only chat if they follow each other
    private boolean canChat(Long a, Long b) {
        return followRepository.existsByFollowerIdAndFollowingId(a, b)
                && followRepository.existsByFollowerIdAndFollowingId(b, a);
    }

    // Hand a waiting message to the recipient, mark it delivered, and tell the sender
        private void deliver(ChatMessage m, WebSocketSession recipientSession) {
        String payload = (m.getAttachmentId() != null)
                ? m.getSenderId() + ":F" + m.getClientId()
                : m.getSenderId() + ":M" + m.getClientId() + "|" + m.getText();

        if (send(recipientSession, payload)) {
            m.setDelivered(true);
            messageRepository.save(m);
            send(sessions.get(m.getSenderId()), m.getRecipientId() + ":D" + m.getClientId());
        }
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Long userId = (Long) session.getAttributes().get("userId");
        if (userId == null) {
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }
        sessions.put(userId, session);

        // Deliver everything that waited while this user was away
        for (ChatMessage m : messageRepository.findByRecipientIdAndDeliveredFalseOrderByIdAsc(userId)) {
                if (m.isDeleted() || m.getClientId() == null || !canChat(m.getSenderId(), userId)) {
                continue;
            }
            deliver(m, session);
        }
    }

    // A message looks like  "<targetUserId>:<data>"
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        Long fromId = (Long) session.getAttributes().get("userId");
        String text = message.getPayload();
        int colon = text.indexOf(':');
        if (fromId == null || colon < 1) {
            return;
        }

        Long toId;
        try {
            toId = Long.parseLong(text.substring(0, colon));
        } catch (NumberFormatException e) {
            return;
        }

        if (!canChat(fromId, toId)) {
        send(session, toId + ":N");
        return;
        }

        String data = text.substring(colon + 1);
        char kind = data.isEmpty() ? ' ' : data.charAt(0);

        // Q = queue a message, H = save a copy of a direct message, E = edit
        if (kind == 'Q' || kind == 'H' || kind == 'E') {
            int bar = data.indexOf('|');
            if (bar < 2) {
                return;
            }
            String cid = data.substring(1, bar);
            String body = data.substring(bar + 1).trim();
            if (!CID.matcher(cid).matches() || body.isEmpty() || body.length() > 500) {
                return;
            }

            if (kind == 'Q') {
                queueMessage(fromId, toId, cid, body);
            } else if (kind == 'H') {
                messageRepository.save(new ChatMessage(fromId, toId, cid, body, true));
            } else {
                editMessage(fromId, toId, cid, body);
            }
            return;
        }

        // X = delete
        if (kind == 'X') {
            String cid = data.substring(1);
            if (CID.matcher(cid).matches()) {
                deleteMessage(fromId, toId, cid);
            }
            return;
        }

                // R = delete only for me
        if (kind == 'R') {
            String cid = data.substring(1);
            if (CID.matcher(cid).matches()) {
                hideForSender(fromId, toId, cid);
            }
            return;
        }

        // Otherwise it is a WebRTC set-up message: pass it on
        WebSocketSession target = sessions.get(toId);
        if (target != null && target.isOpen()) {
            send(target, fromId + ":" + data);
        } else {
            send(session, toId + ":{\"type\":\"offline\"}");
        }
    }

    private void queueMessage(Long fromId, Long toId, String cid, String body) {
        ChatMessage saved = messageRepository.save(new ChatMessage(fromId, toId, cid, body, false));

        WebSocketSession target = sessions.get(toId);
        if (target != null && target.isOpen()) {
            deliver(saved, target);
        }
    }

    // Messages can be changed for one minute only
    private boolean withinOneMinute(ChatMessage m) {
        return m.getCreatedAt() != null
                && Duration.between(m.getCreatedAt(), LocalDateTime.now()).getSeconds() < 60;
    }

        private void editMessage(Long fromId, Long toId, String cid, String body) {
        messageRepository.findFirstByClientIdAndSenderId(cid, fromId).ifPresent(m -> {
            if (m.isDeleted() || !m.getRecipientId().equals(toId)) {
                return;
            }
            if (!withinOneMinute(m)) {
                send(sessions.get(fromId), toId + ":L");
                return;
            }
            m.setText(body);
            m.setEdited(true);
            messageRepository.save(m);
            send(sessions.get(toId), fromId + ":E" + cid + "|" + body);
        });
    }

    private void deleteMessage(Long fromId, Long toId, String cid) {
        messageRepository.findFirstByClientIdAndSenderId(cid, fromId).ifPresent(m -> {
            if (!m.getRecipientId().equals(toId)) {
                return;
            }
            if (!withinOneMinute(m)) {
                send(sessions.get(fromId), toId + ":L");
                return;
            }
            m.setDeleted(true);
            m.setText("");
            if (m.getAttachmentId() != null) {
                attachmentRepository.deleteById(m.getAttachmentId());
                m.clearAttachment();
            }
            messageRepository.save(m);
            send(sessions.get(toId), fromId + ":X" + cid);
        });
    }

    private void hideForSender(Long fromId, Long toId, String cid) {
        messageRepository.findFirstByClientIdAndSenderId(cid, fromId).ifPresent(m -> {
            if (!m.getRecipientId().equals(toId)) {
                return;
            }
            if (!withinOneMinute(m)) {
                send(sessions.get(fromId), toId + ":L");
                return;
            }
            m.setHiddenBySender(true);
            messageRepository.save(m);
        });
    }

    // Called by the controller after a file was uploaded
    public void pushToRecipient(ChatMessage m) {
        WebSocketSession target = sessions.get(m.getRecipientId());
        if (target != null && target.isOpen()) {
            deliver(m, target);
        }
    }

    // Tell a user's page that someone was added to (or removed from) their chat list
    public void notifyContactChange(Long toUserId, Long aboutUserId, boolean mutual) {
        send(sessions.get(toUserId), aboutUserId + ":" + (mutual ? "C1" : "C0"));
    }

    // Tell the sender of a follow request that it was confirmed
    public void notifyFollowAccepted(Long senderId, Long accepterId, boolean mutual) {
        send(sessions.get(senderId), accepterId + ":" + (mutual ? "Y1" : "Y0"));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long userId = (Long) session.getAttributes().get("userId");
        if (userId != null) {
            sessions.remove(userId, session);
        }
    }
}