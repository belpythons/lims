/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.WaterRoutine;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WaterRoutineRepository
extends JpaRepository<WaterRoutine, Long> {
    @Query(value="SELECT w FROM WaterRoutine w\nWHERE (:start IS NULL OR w.shiftDate >= :start)\n  AND (:end IS NULL OR w.shiftDate <= :end)\n  AND (:shift IS NULL OR :shift = '' OR w.shift = :shift)\n  AND (:plant IS NULL OR :plant = '' OR w.plant = :plant)\n  AND (:unit IS NULL OR :unit = '' OR w.unit = :unit)\n  AND (:subUnit IS NULL OR :subUnit = '' OR w.subUnit = :subUnit)\nORDER BY w.shiftDate DESC, w.id DESC\n")
    public Page<WaterRoutine> search(@Param(value="start") LocalDate var1, @Param(value="end") LocalDate var2, @Param(value="shift") String var3, @Param(value="plant") String var4, @Param(value="unit") String var5, @Param(value="subUnit") String var6, Pageable var7);

    public long countByShiftDateBetween(LocalDate var1, LocalDate var2);
}

