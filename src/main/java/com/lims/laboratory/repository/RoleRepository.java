package com.lims.laboratory.repository;

import com.lims.laboratory.model.Role;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository
extends JpaRepository<Role, Long> {
    public Optional<Role> findByName(String var1);

    public boolean existsByName(String var1);
}

