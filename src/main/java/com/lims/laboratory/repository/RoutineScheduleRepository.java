package com.lims.laboratory.repository;

import com.lims.laboratory.model.RoutineSchedule;
import com.lims.laboratory.model.Shift;
import java.time.DayOfWeek;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoutineScheduleRepository
extends JpaRepository<RoutineSchedule, Long> {
    public List<RoutineSchedule> findByDayOfWeekAndShiftAndActiveTrue(DayOfWeek var1, Shift var2);

    public List<RoutineSchedule> findAllByOrderByDayOfWeekAscShiftAsc();
}

