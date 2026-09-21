/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.HelpDeskTicket;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HelpDeskTicketRepository
extends JpaRepository<HelpDeskTicket, Long> {
    public List<HelpDeskTicket> findAllByOrderByCreatedAtDesc();

    public List<HelpDeskTicket> findByStatus(HelpDeskTicket.TicketStatus var1);

    public List<HelpDeskTicket> findByReporterIdOrderByCreatedAtDesc(Long var1);

    public List<HelpDeskTicket> findByAssigneeIdOrderByCreatedAtDesc(Long var1);
}

