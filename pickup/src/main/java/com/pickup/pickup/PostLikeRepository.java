package com.pickup.pickup;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

public interface PostLikeRepository extends JpaRepository<PostLike, Long> {

    boolean existsByPostIdAndUserId(Long postId, Long userId);

    long countByPostId(Long postId);

    List<PostLike> findByPostIdIn(Collection<Long> postIds);

    @Transactional
    void deleteByPostIdAndUserId(Long postId, Long userId);
}