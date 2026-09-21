/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.Rack;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RackRepository
extends JpaRepository<Rack, Long> {
    public Optional<Rack> findByRackCode(String var1);

    public List<Rack> findAllByOrderByRackNameAsc();

    public List<Rack> findByRoom(String var1);
}

