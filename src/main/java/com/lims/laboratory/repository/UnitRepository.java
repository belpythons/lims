package com.lims.laboratory.repository;

import com.lims.laboratory.model.Unit;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UnitRepository
extends JpaRepository<Unit, Long> {
    List<Unit> findByDetailAreaIdAndActiveTrueOrderBySortOrderAscNameAsc(Long detailAreaId);

    List<Unit> findByDetailAreaIdOrderBySortOrderAscNameAsc(Long detailAreaId);
}
