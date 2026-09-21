/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.LhuForm;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LhuFormRepository
extends JpaRepository<LhuForm, Long> {
    public Optional<LhuForm> findByFormNumber(String var1);

    public Page<LhuForm> findAllByOrderByCreatedAtDesc(Pageable var1);

    public List<LhuForm> findByStatus(LhuForm.FormStatus var1);

    public List<LhuForm> findByAnalystIdOrderByCreatedAtDesc(Long var1);

    @Query(value="SELECT f FROM LhuForm f WHERE f.formDate BETWEEN :start AND :end ORDER BY f.formDate DESC")
    public List<LhuForm> findByDateRange(@Param(value="start") LocalDate var1, @Param(value="end") LocalDate var2);

    @Query(value="SELECT COUNT(f), f.status FROM LhuForm f WHERE f.formDate BETWEEN :start AND :end GROUP BY f.status")
    public List<Object[]> getFormStatusSummary(@Param(value="start") LocalDate var1, @Param(value="end") LocalDate var2);
}

