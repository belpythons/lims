/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.SampleTest;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SampleTestRepository
extends JpaRepository<SampleTest, Long> {
    @Query(value="SELECT t FROM SampleTest t WHERE t.parameter.id = :paramId AND t.resultValue IS NOT NULL ORDER BY t.enteredAt ASC")
    public List<SampleTest> findByParameterForTrend(@Param(value="paramId") Long var1);

    @Query(value="SELECT DISTINCT t.parameter.id FROM SampleTest t WHERE t.resultValue IS NOT NULL")
    public List<Long> findDistinctParameterIds();
}

