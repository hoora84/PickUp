package com.pickup.pickup;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

public interface FollowRequestRepository extends JpaRepository<FollowRequest, Long> {

    boolean existsBySenderIdAndTargetId(Long senderId, Long targetId);

    List<FollowRequest> findBySenderId(Long senderId);

    List<FollowRequest> findByTargetIdOrderByIdDesc(Long targetId);

    @Transactional
    void deleteBySenderIdAndTargetId(Long senderId, Long targetId);
}