/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.service;

import com.badak.laboratory.model.HelpDeskTicket;
import com.badak.laboratory.model.User;
import com.badak.laboratory.repository.HelpDeskTicketRepository;
import com.badak.laboratory.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HelpDeskService {
    private final HelpDeskTicketRepository ticketRepository;
    private final UserRepository userRepository;

    public HelpDeskService(HelpDeskTicketRepository ticketRepository, UserRepository userRepository) {
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
    }

    public List<HelpDeskTicket> findAll() {
        return this.ticketRepository.findAllByOrderByCreatedAtDesc();
    }

    public Optional<HelpDeskTicket> findById(Long id) {
        return this.ticketRepository.findById(id);
    }

    public List<HelpDeskTicket> findByStatus(HelpDeskTicket.TicketStatus status) {
        return this.ticketRepository.findByStatus(status);
    }

    @Transactional
    public HelpDeskTicket createTicket(HelpDeskTicket ticket, Long reporterId) {
        ticket.setReporter((User)this.userRepository.findById(reporterId).orElseThrow(() -> new RuntimeException("User tidak ditemukan")));
        ticket.setTicketCode(this.generateTicketCode());
        ticket.setStatus(HelpDeskTicket.TicketStatus.OPEN);
        return this.ticketRepository.save(ticket);
    }

    @Transactional
    public HelpDeskTicket assignTicket(Long ticketId, Long assigneeId) {
        HelpDeskTicket t = (HelpDeskTicket)this.ticketRepository.findById(ticketId).orElseThrow(() -> new RuntimeException("Ticket tidak ditemukan"));
        t.setAssignee(this.userRepository.findById(assigneeId).orElse(null));
        t.setStatus(HelpDeskTicket.TicketStatus.IN_PROGRESS);
        return this.ticketRepository.save(t);
    }

    @Transactional
    public HelpDeskTicket resolveTicket(Long ticketId, String resolution) {
        HelpDeskTicket t = (HelpDeskTicket)this.ticketRepository.findById(ticketId).orElseThrow(() -> new RuntimeException("Ticket tidak ditemukan"));
        t.setResolution(resolution);
        t.setResolvedAt(LocalDateTime.now());
        t.setStatus(HelpDeskTicket.TicketStatus.RESOLVED);
        return this.ticketRepository.save(t);
    }

    @Transactional
    public HelpDeskTicket closeTicket(Long ticketId) {
        HelpDeskTicket t = (HelpDeskTicket)this.ticketRepository.findById(ticketId).orElseThrow(() -> new RuntimeException("Ticket tidak ditemukan"));
        t.setStatus(HelpDeskTicket.TicketStatus.CLOSED);
        return this.ticketRepository.save(t);
    }

    private String generateTicketCode() {
        long count = this.ticketRepository.count() + 1L;
        return String.format("TICKET-%05d", count);
    }
}

