/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.RlsRequest;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RlsRequestRepository
extends JpaRepository<RlsRequest, Long> {
    public Optional<RlsRequest> findByRequestCode(String var1);

    public Page<RlsRequest> findAllByOrderByCreatedAtDesc(Pageable var1);

    public List<RlsRequest> findByStatus(RlsRequest.RlsStatus var1);

    public List<RlsRequest> findByStatusInOrderByCreatedAtDesc(List<RlsRequest.RlsStatus> var1);

    @Query(value="SELECT r FROM RlsRequest r WHERE r.requestDate BETWEEN :start AND :end ORDER BY r.requestDate DESC")
    public List<RlsRequest> findByDateRange(@Param(value="start") LocalDate var1, @Param(value="end") LocalDate var2);

    public List<RlsRequest> findByAnalystIdOrderByCreatedAtDesc(Long var1);

    @Query(value="SELECT r FROM RlsRequest r WHERE (:code IS NULL OR LOWER(r.requestCode) LIKE LOWER(CONCAT('%',:code,'%'))) AND (:status IS NULL OR r.status = :status) AND (:fromDate IS NULL OR r.requestDate >= :fromDate) AND (:toDate IS NULL OR r.requestDate <= :toDate) AND (:source IS NULL OR LOWER(r.sampleSourceDetail) LIKE LOWER(CONCAT('%',:source,'%')) OR                     (r.sampleSourceType IS NOT NULL AND LOWER(CAST(r.sampleSourceType AS string)) LIKE LOWER(CONCAT('%',:source,'%')))) AND (:keyword IS NULL OR LOWER(r.requestCode) LIKE LOWER(CONCAT('%',:keyword,'%'))                   OR LOWER(r.typeOfSample) LIKE LOWER(CONCAT('%',:keyword,'%'))                   OR LOWER(COALESCE(r.parameter,'')) LIKE LOWER(CONCAT('%',:keyword,'%'))                   OR LOWER(COALESCE(r.fileDescription,'')) LIKE LOWER(CONCAT('%',:keyword,'%')))")
    public Page<RlsRequest> searchRls(@Param(value="code") String var1, @Param(value="status") RlsRequest.RlsStatus var2, @Param(value="fromDate") LocalDate var3, @Param(value="toDate") LocalDate var4, @Param(value="source") String var5, @Param(value="keyword") String var6, Pageable var7);

    @Query(value="SELECT COUNT(r), r.status FROM RlsRequest r WHERE r.requestDate BETWEEN :start AND :end GROUP BY r.status")
    public List<Object[]> getStatusSummary(@Param(value="start") LocalDate var1, @Param(value="end") LocalDate var2);
}

