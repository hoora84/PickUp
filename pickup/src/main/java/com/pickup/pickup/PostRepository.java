package com.pickup.pickup;

import java.util.List;
import java.util.Collection;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PostRepository extends JpaRepository<Post, Long> {
    List<Post> findByAuthorIdOrderByIdDesc(Long authorId);
    List<Post> findTop50ByAuthorIdInOrderByIdDesc(Collection<Long> authorIds);
    long countByAuthorId(Long authorId);
}