package com.pickup.pickup;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface PostCommentRepository extends JpaRepository<PostComment, Long> {

    List<PostComment> findByPostIdOrderByIdAsc(Long postId);

    @Query("select c.postId, count(c) from PostComment c where c.postId in :ids group by c.postId")
    List<Object[]> countByPostIds(@Param("ids") Collection<Long> ids);

    @Transactional
    void deleteByParentId(Long parentId);

    List<PostComment> findByParentId(Long parentId);
}