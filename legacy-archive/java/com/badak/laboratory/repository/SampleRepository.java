/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.Sample;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SampleRepository
extends JpaRepository<Sample, Long> {
    public List<Sample> findByStatusOrderByCreatedAtDesc(String var1);

    public List<Sample> findTop200ByOrderByCreatedAtDesc();

    public long countByStatus(String var1);
}

