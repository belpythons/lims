/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository
extends JpaRepository<User, Long> {
    public Optional<User> findByUsername(String var1);

    public Optional<User> findByEmployeeId(String var1);

    public boolean existsByUsername(String var1);
}

