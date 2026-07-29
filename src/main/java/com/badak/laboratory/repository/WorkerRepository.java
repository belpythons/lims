/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.Worker;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkerRepository
extends JpaRepository<Worker, Long> {
    public List<Worker> findByActiveTrueOrderByNameAsc();

    public Optional<Worker> findFirstByNopeg(String var1);

    public List<Worker> findTop20ByActiveTrueAndNameContainingIgnoreCaseOrderByNameAsc(String var1);
}

