package com.pickup.pickup;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

public interface CommentLikeRepository extends JpaRepository<CommentLike, Long> {

    boolean existsByCommentIdAndUserId(Long commentId, Long userId);

    long countByCommentId(Long commentId);

    List<CommentLike> findByCommentIdIn(Collection<Long> commentIds);

    @Transactional
    void deleteByCommentIdAndUserId(Long commentId, Long userId);

    @Transactional
    void deleteByCommentId(Long commentId);
}