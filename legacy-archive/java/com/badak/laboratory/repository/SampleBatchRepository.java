/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.SampleBatch;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SampleBatchRepository
extends JpaRepository<SampleBatch, Long> {
    public List<SampleBatch> findTop50ByOrderByCreatedAtDesc();
}

