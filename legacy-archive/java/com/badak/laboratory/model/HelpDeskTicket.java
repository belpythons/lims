/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import com.badak.laboratory.model.User;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import javax.validation.constraints.NotBlank;
import java.time.LocalDateTime;

@Entity
@Table(name="helpdesk_tickets")
public class HelpDeskTicket {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="helpdesk_tickets_seq")
    @SequenceGenerator(name="helpdesk_tickets_seq", sequenceName="SEQ_HELPDESK_TICKETS", allocationSize=1)
    private Long id;
    @NotBlank
    @Column(name="ticket_code", unique=true, nullable=false, length=50)
    private String ticketCode;
    @NotBlank
    @Column(nullable=false, length=200)
    private String subject;
    @Column(nullable=false, length=2000)
    private String description;
    @Enumerated(value=EnumType.STRING)
    @Column(nullable=false, length=20)
    private TicketCategory category;
    @Enumerated(value=EnumType.STRING)
    @Column(nullable=false, length=15)
    private TicketPriority priority;
    @Enumerated(value=EnumType.STRING)
    @Column(nullable=false, length=15)
    private TicketStatus status;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="reporter_id", nullable=false)
    private User reporter;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="assignee_id")
    private User assignee;
    @Column(length=2000)
    private String resolution;
    @Column(name="resolved_at")
    private LocalDateTime resolvedAt;
    @Column(name="created_at")
    private LocalDateTime createdAt;

    private static TicketCategory $default$category() {
        return TicketCategory.GENERAL;
    }

    private static TicketPriority $default$priority() {
        return TicketPriority.NORMAL;
    }

    private static TicketStatus $default$status() {
        return TicketStatus.OPEN;
    }

    private static LocalDateTime $default$createdAt() {
        return LocalDateTime.now();
    }

    public static HelpDeskTicketBuilder builder() {
        return new HelpDeskTicketBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getTicketCode() {
        return this.ticketCode;
    }

    public String getSubject() {
        return this.subject;
    }

    public String getDescription() {
        return this.description;
    }

    public TicketCategory getCategory() {
        return this.category;
    }

    public TicketPriority getPriority() {
        return this.priority;
    }

    public TicketStatus getStatus() {
        return this.status;
    }

    public User getReporter() {
        return this.reporter;
    }

    public User getAssignee() {
        return this.assignee;
    }

    public String getResolution() {
        return this.resolution;
    }

    public LocalDateTime getResolvedAt() {
        return this.resolvedAt;
    }

    public LocalDateTime getCreatedAt() {
        return this.createdAt;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setTicketCode(String ticketCode) {
        this.ticketCode = ticketCode;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setCategory(TicketCategory category) {
        this.category = category;
    }

    public void setPriority(TicketPriority priority) {
        this.priority = priority;
    }

    public void setStatus(TicketStatus status) {
        this.status = status;
    }

    public void setReporter(User reporter) {
        this.reporter = reporter;
    }

    public void setAssignee(User assignee) {
        this.assignee = assignee;
    }

    public void setResolution(String resolution) {
        this.resolution = resolution;
    }

    public void setResolvedAt(LocalDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public HelpDeskTicket() {
        this.category = HelpDeskTicket.$default$category();
        this.priority = HelpDeskTicket.$default$priority();
        this.status = HelpDeskTicket.$default$status();
        this.createdAt = HelpDeskTicket.$default$createdAt();
    }

    public HelpDeskTicket(Long id, String ticketCode, String subject, String description, TicketCategory category, TicketPriority priority, TicketStatus status, User reporter, User assignee, String resolution, LocalDateTime resolvedAt, LocalDateTime createdAt) {
        this.id = id;
        this.ticketCode = ticketCode;
        this.subject = subject;
        this.description = description;
        this.category = category;
        this.priority = priority;
        this.status = status;
        this.reporter = reporter;
        this.assignee = assignee;
        this.resolution = resolution;
        this.resolvedAt = resolvedAt;
        this.createdAt = createdAt;
    }

    public static enum TicketCategory {
        GENERAL,
        EQUIPMENT,
        IT_SYSTEM,
        SAFETY,
        PROCEDURE,
        OTHER;

    }

    public static enum TicketPriority {
        LOW,
        NORMAL,
        HIGH,
        URGENT;

    }

    public static enum TicketStatus {
        OPEN,
        IN_PROGRESS,
        RESOLVED,
        CLOSED;

    }

    public static class HelpDeskTicketBuilder {
        private Long id;
        private String ticketCode;
        private String subject;
        private String description;
        private boolean category$set;
        private TicketCategory category$value;
        private boolean priority$set;
        private TicketPriority priority$value;
        private boolean status$set;
        private TicketStatus status$value;
        private User reporter;
        private User assignee;
        private String resolution;
        private LocalDateTime resolvedAt;
        private boolean createdAt$set;
        private LocalDateTime createdAt$value;

        HelpDeskTicketBuilder() {
        }

        public HelpDeskTicketBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public HelpDeskTicketBuilder ticketCode(String ticketCode) {
            this.ticketCode = ticketCode;
            return this;
        }

        public HelpDeskTicketBuilder subject(String subject) {
            this.subject = subject;
            return this;
        }

        public HelpDeskTicketBuilder description(String description) {
            this.description = description;
            return this;
        }

        public HelpDeskTicketBuilder category(TicketCategory category) {
            this.category$value = category;
            this.category$set = true;
            return this;
        }

        public HelpDeskTicketBuilder priority(TicketPriority priority) {
            this.priority$value = priority;
            this.priority$set = true;
            return this;
        }

        public HelpDeskTicketBuilder status(TicketStatus status) {
            this.status$value = status;
            this.status$set = true;
            return this;
        }

        public HelpDeskTicketBuilder reporter(User reporter) {
            this.reporter = reporter;
            return this;
        }

        public HelpDeskTicketBuilder assignee(User assignee) {
            this.assignee = assignee;
            return this;
        }

        public HelpDeskTicketBuilder resolution(String resolution) {
            this.resolution = resolution;
            return this;
        }

        public HelpDeskTicketBuilder resolvedAt(LocalDateTime resolvedAt) {
            this.resolvedAt = resolvedAt;
            return this;
        }

        public HelpDeskTicketBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt$value = createdAt;
            this.createdAt$set = true;
            return this;
        }

        public HelpDeskTicket build() {
            TicketCategory category$value = this.category$value;
            if (!this.category$set) {
                category$value = HelpDeskTicket.$default$category();
            }
            TicketPriority priority$value = this.priority$value;
            if (!this.priority$set) {
                priority$value = HelpDeskTicket.$default$priority();
            }
            TicketStatus status$value = this.status$value;
            if (!this.status$set) {
                status$value = HelpDeskTicket.$default$status();
            }
            LocalDateTime createdAt$value = this.createdAt$value;
            if (!this.createdAt$set) {
                createdAt$value = HelpDeskTicket.$default$createdAt();
            }
            return new HelpDeskTicket(this.id, this.ticketCode, this.subject, this.description, category$value, priority$value, status$value, this.reporter, this.assignee, this.resolution, this.resolvedAt, createdAt$value);
        }

        public String toString() {
            return "HelpDeskTicket.HelpDeskTicketBuilder(id=" + this.id + ", ticketCode=" + this.ticketCode + ", subject=" + this.subject + ", description=" + this.description + ", category$value=" + String.valueOf((Object)this.category$value) + ", priority$value=" + String.valueOf((Object)this.priority$value) + ", status$value=" + String.valueOf((Object)this.status$value) + ", reporter=" + String.valueOf(this.reporter) + ", assignee=" + String.valueOf(this.assignee) + ", resolution=" + this.resolution + ", resolvedAt=" + String.valueOf(this.resolvedAt) + ", createdAt$value=" + String.valueOf(this.createdAt$value) + ")";
        }
    }
}

