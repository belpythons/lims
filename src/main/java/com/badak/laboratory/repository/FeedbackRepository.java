/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.Feedback;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeedbackRepository
extends JpaRepository<Feedback, Long> {
    public List<Feedback> findAllByOrderByCreatedAtDesc();

    public long countByReadFalse();
}

