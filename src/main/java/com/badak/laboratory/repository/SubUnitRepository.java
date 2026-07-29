package com.badak.laboratory.repository;

import com.badak.laboratory.model.SubUnit;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubUnitRepository
extends JpaRepository<SubUnit, Long> {
    List<SubUnit> findByUnitIdAndActiveTrueOrderBySortOrderAscNameAsc(Long unitId);

    List<SubUnit> findByUnitIdOrderBySortOrderAscNameAsc(Long unitId);
}
