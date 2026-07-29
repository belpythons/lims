/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.ActivityLog;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ActivityLogRepository
extends JpaRepository<ActivityLog, Long> {
    public Page<ActivityLog> findAllByOrderByCreatedAtDesc(Pageable var1);

    public List<ActivityLog> findByUsernameOrderByCreatedAtDesc(String var1);

    @Query(value="SELECT a FROM ActivityLog a WHERE a.createdAt BETWEEN :start AND :end ORDER BY a.createdAt DESC")
    public List<ActivityLog> findByDateRange(@Param(value="start") LocalDateTime var1, @Param(value="end") LocalDateTime var2);

    @Query(value="SELECT a FROM ActivityLog a WHERE a.username = :username AND a.createdAt BETWEEN :start AND :end ORDER BY a.createdAt DESC")
    public List<ActivityLog> findByUserAndDateRange(@Param(value="username") String var1, @Param(value="start") LocalDateTime var2, @Param(value="end") LocalDateTime var3);

    public void deleteByCreatedAtBefore(LocalDateTime var1);
}

