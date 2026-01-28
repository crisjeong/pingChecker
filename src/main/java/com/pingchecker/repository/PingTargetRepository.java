package com.pingchecker.repository;

import com.pingchecker.domain.PingTarget;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PingTargetRepository extends JpaRepository<PingTarget, Long> {
    
    List<PingTarget> findByEnabledTrue();
    
    List<PingTarget> findByHost(String host);
    
    boolean existsByHostAndPort(String host, Integer port);
}
