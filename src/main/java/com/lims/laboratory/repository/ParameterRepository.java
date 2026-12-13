package com.lims.laboratory.repository;

import com.lims.laboratory.model.Parameter;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParameterRepository
extends JpaRepository<Parameter, Long> {
    public List<Parameter> findBySubstanceIdAndActiveTrueOrderBySortOrderAscNameAsc(Long var1);

    public List<Parameter> findBySubstanceIdOrderBySortOrderAscNameAsc(Long var1);
}

