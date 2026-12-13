package com.lims.laboratory.repository;

import com.lims.laboratory.model.Feedback;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeedbackRepository
extends JpaRepository<Feedback, Long> {
    public List<Feedback> findAllByOrderByCreatedAtDesc();

    public long countByReadFalse();
}

