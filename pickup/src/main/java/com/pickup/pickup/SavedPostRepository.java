package com.pickup.pickup;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

public interface SavedPostRepository extends JpaRepository<SavedPost, Long> {

    boolean existsByUserIdAndPostId(Long userId, Long postId);

    List<SavedPost> findByUserIdOrderByIdDesc(Long userId);

    List<SavedPost> findByUserIdAndPostIdIn(Long userId, Collection<Long> postIds);

    @Transactional
    void deleteByUserIdAndPostId(Long userId, Long postId);
}