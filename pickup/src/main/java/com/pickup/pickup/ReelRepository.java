package com.pickup.pickup;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ReelRepository extends JpaRepository<Reel, Long> {
    List<Reel> findTop30ByAuthorIdInOrderByIdDesc(Collection<Long> authorIds);
}