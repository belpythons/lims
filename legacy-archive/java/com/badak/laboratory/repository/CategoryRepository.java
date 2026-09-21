/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.Category;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository
extends JpaRepository<Category, Long> {
    public List<Category> findAllByOrderByNameAsc();
}

