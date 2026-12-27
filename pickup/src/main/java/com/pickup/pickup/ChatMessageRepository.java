package com.pickup.pickup;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findByRecipientIdAndDeliveredFalseOrderByIdAsc(Long recipientId);

    @Query("select m from ChatMessage m "
         + "where (m.senderId = :a and m.recipientId = :b) "
         + "or (m.senderId = :b and m.recipientId = :a) "
         + "order by m.id asc")
    List<ChatMessage> findConversation(@Param("a") Long a, @Param("b") Long b);

    List<ChatMessage> findBySenderIdOrRecipientId(Long senderId, Long recipientId);
    Optional<ChatMessage> findFirstByClientIdAndSenderId(String clientId, Long senderId);

    Optional<ChatMessage> findFirstByAttachmentId(Long attachmentId);

    List<ChatMessage> findByRecipientIdAndSeenFalse(Long recipientId);

    List<ChatMessage> findBySenderIdAndRecipientIdAndSeenFalse(Long senderId, Long recipientId);
}