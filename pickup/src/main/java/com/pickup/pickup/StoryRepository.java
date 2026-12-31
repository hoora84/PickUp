package com.pickup.pickup;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface StoryRepository extends JpaRepository<Story, Long> {
    List<Story> findByAuthorIdInAndCreatedAtAfterOrderByIdAsc(Collection<Long> authorIds, LocalDateTime since);
}