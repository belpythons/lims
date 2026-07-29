/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.service;

import com.badak.laboratory.model.ActivityLog;
import com.badak.laboratory.repository.ActivityLogRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class ActivityLogService {
    private final ActivityLogRepository logRepository;

    public ActivityLogService(ActivityLogRepository logRepository) {
        this.logRepository = logRepository;
    }

    public void log(String username, String action, String description, String ipAddress, String pageUrl) {
        ActivityLog entry = ActivityLog.builder().username(username).action(action).description((String)(description != null && description.length() > 500 ? description.substring(0, 497) + "..." : description)).ipAddress(ipAddress).pageUrl((String)(pageUrl != null && pageUrl.length() > 500 ? pageUrl.substring(0, 497) + "..." : pageUrl)).build();
        this.logRepository.save(entry);
    }

    public Page<ActivityLog> findAll(Pageable pageable) {
        return this.logRepository.findAllByOrderByCreatedAtDesc(pageable);
    }

    public List<ActivityLog> findByUser(String username) {
        return this.logRepository.findByUsernameOrderByCreatedAtDesc(username);
    }

    public List<ActivityLog> findByDateRange(LocalDate start, LocalDate end) {
        return this.logRepository.findByDateRange(start.atStartOfDay(), end.plusDays(1L).atStartOfDay());
    }

    public List<ActivityLog> findByUserAndDateRange(String username, LocalDate start, LocalDate end) {
        return this.logRepository.findByUserAndDateRange(username, start.atStartOfDay(), end.plusDays(1L).atStartOfDay());
    }

    public long count() {
        return this.logRepository.count();
    }
}

