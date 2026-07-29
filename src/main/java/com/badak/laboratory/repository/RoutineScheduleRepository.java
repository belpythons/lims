/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.RoutineSchedule;
import com.badak.laboratory.model.Shift;
import java.time.DayOfWeek;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoutineScheduleRepository
extends JpaRepository<RoutineSchedule, Long> {
    public List<RoutineSchedule> findByDayOfWeekAndShiftAndActiveTrue(DayOfWeek var1, Shift var2);

    public List<RoutineSchedule> findAllByOrderByDayOfWeekAscShiftAsc();
}

