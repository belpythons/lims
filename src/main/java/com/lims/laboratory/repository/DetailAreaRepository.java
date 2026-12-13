package com.lims.laboratory.repository;

import com.lims.laboratory.model.DetailArea;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetailAreaRepository
extends JpaRepository<DetailArea, Long> {
    public List<DetailArea> findByAreaIdAndActiveTrueOrderBySortOrderAscNameAsc(Long var1);

    public List<DetailArea> findByAreaIdOrderBySortOrderAscNameAsc(Long var1);

    public List<DetailArea> findAllByOrderByAreaSortOrderAscNameAsc();
}

