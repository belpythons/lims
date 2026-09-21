/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.LabModuleRecord;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LabModuleRecordRepository
extends JpaRepository<LabModuleRecord, Long> {
    @Query(value="SELECT r FROM LabModuleRecord r\nWHERE r.moduleSlug = :slug\n  AND (:start IS NULL OR r.shiftDate >= :start)\n  AND (:end IS NULL OR r.shiftDate <= :end)\n  AND (:shift IS NULL OR :shift = '' OR r.shift = :shift)\n  AND (:status IS NULL OR r.status = :status)\n  AND (:keyword IS NULL OR :keyword = ''\n       OR LOWER(r.sampleCode)    LIKE LOWER(CONCAT('%', :keyword, '%'))\n       OR LOWER(r.sampleSource)  LIKE LOWER(CONCAT('%', :keyword, '%'))\n       OR LOWER(r.plant)         LIKE LOWER(CONCAT('%', :keyword, '%'))\n       OR LOWER(r.train)         LIKE LOWER(CONCAT('%', :keyword, '%'))\n       OR LOWER(r.subUnit)       LIKE LOWER(CONCAT('%', :keyword, '%'))\n       OR LOWER(r.parameterName) LIKE LOWER(CONCAT('%', :keyword, '%'))\n       OR LOWER(r.testMethod)    LIKE LOWER(CONCAT('%', :keyword, '%')))\nORDER BY r.shiftDate DESC, r.id DESC\n")
    public Page<LabModuleRecord> search(@Param(value="slug") String var1, @Param(value="start") LocalDate var2, @Param(value="end") LocalDate var3, @Param(value="shift") String var4, @Param(value="status") LabModuleRecord.Status var5, @Param(value="keyword") String var6, Pageable var7);

    public long countByModuleSlugAndSampleCodeStartingWith(String var1, String var2);

    public long countByModuleSlug(String var1);

    public long countByModuleSlugAndStatus(String var1, LabModuleRecord.Status var2);
}

