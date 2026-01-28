package com.pingchecker.repository;

import com.pingchecker.domain.PingResult;
import com.pingchecker.domain.PingTarget;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PingResultRepository extends JpaRepository<PingResult, Long> {
    
    Page<PingResult> findByTargetOrderByCheckedAtDesc(PingTarget target, Pageable pageable);
    
    @Query("SELECT pr FROM PingResult pr WHERE pr.target.id = :targetId ORDER BY pr.checkedAt DESC")
    List<PingResult> findLatestByTargetId(@Param("targetId") Long targetId, Pageable pageable);
    
    @Query("SELECT pr FROM PingResult pr WHERE pr.target.id = :targetId ORDER BY pr.checkedAt DESC LIMIT 1")
    Optional<PingResult> findLatestByTargetId(@Param("targetId") Long targetId);
    
    List<PingResult> findByCheckedAtBefore(LocalDateTime dateTime);
    
    void deleteByCheckedAtBefore(LocalDateTime dateTime);
}
