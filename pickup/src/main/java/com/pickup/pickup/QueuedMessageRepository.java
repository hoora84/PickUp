package com.pickup.pickup;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QueuedMessageRepository extends JpaRepository<QueuedMessage, Long> {
    List<QueuedMessage> findByRecipientIdOrderByIdAsc(Long recipientId);
}