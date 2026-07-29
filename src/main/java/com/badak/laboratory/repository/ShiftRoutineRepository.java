/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.Shift;
import com.badak.laboratory.model.ShiftRoutine;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShiftRoutineRepository
extends JpaRepository<ShiftRoutine, Long> {
    public List<ShiftRoutine> findByShiftAndActiveTrueOrderBySubstanceNameAsc(Shift var1);

    public List<ShiftRoutine> findByShiftOrderBySubstanceNameAsc(Shift var1);

    public Optional<ShiftRoutine> findFirstByShiftAndSubstanceId(Shift var1, Long var2);
}

