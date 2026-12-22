package com.pickup.pickup;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
public class SignalingHandler extends TextWebSocketHandler {

    private final Map<Long, WebSocketSession> sessions = new ConcurrentHashMap<>();

    private final ChatMessageRepository messageRepository;
    private final FollowRepository followRepository;

    public SignalingHandler(ChatMessageRepository messageRepository,
                            FollowRepository followRepository) {
        this.messageRepository = messageRepository;
        this.followRepository = followRepository;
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

    // People can only chat if one of them follows the other
    private boolean canChat(Long a, Long b) {
        return followRepository.existsByFollowerIdAndFollowingId(a, b)
                || followRepository.existsByFollowerIdAndFollowingId(b, a);
    }

    // Hand a waiting message to the recipient, mark it delivered, and tell the sender
    private void deliver(ChatMessage m, WebSocketSession recipientSession) {
        if (send(recipientSession, m.getSenderId() + ":M|" + m.getText())) {
            m.setDelivered(true);
            messageRepository.save(m);
            send(sessions.get(m.getSenderId()), m.getRecipientId() + ":D|" + m.getId());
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
            return;
        }

        String data = text.substring(colon + 1);

        // "Q<ref>|<text>": a message that must be delivered now or later
        if (data.startsWith("Q")) {
            queueMessage(session, fromId, toId, data);
            return;
        }

        // "H|<text>": a copy of a message that already went directly through WebRTC
        if (data.startsWith("H|")) {
            saveDirectMessage(fromId, toId, data.substring(2));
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

    private void queueMessage(WebSocketSession session, Long fromId, Long toId, String data) {
        int bar = data.indexOf('|');
        if (bar < 2) {
            return;
        }

        String ref = data.substring(1, bar);
        String body = data.substring(bar + 1).trim();
        if (body.isEmpty() || body.length() > 500) {
            return;
        }

        ChatMessage saved = messageRepository.save(new ChatMessage(fromId, toId, body, false));
        send(session, toId + ":A" + ref + "|" + saved.getId());

        WebSocketSession target = sessions.get(toId);
        if (target != null && target.isOpen()) {
            deliver(saved, target);
        }
    }

    private void saveDirectMessage(Long fromId, Long toId, String body) {
        body = body.trim();
        if (body.isEmpty() || body.length() > 500) {
            return;
        }
        messageRepository.save(new ChatMessage(fromId, toId, body, true));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long userId = (Long) session.getAttributes().get("userId");
        if (userId != null) {
            sessions.remove(userId, session);
        }
    }
}