/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import com.badak.laboratory.model.User;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name="chat_messages")
public class ChatMessage {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="chat_messages_seq")
    @SequenceGenerator(name="chat_messages_seq", sequenceName="SEQ_CHAT_MESSAGES", allocationSize=1)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="user_id", nullable=false)
    private User user;
    @Column(name="sender_type", nullable=false, length=10)
    private String senderType;
    @Column(nullable=false, length=2000)
    private String message;
    @Column(name="response", length=4000)
    private String response;
    @Column(name="intent", length=50)
    private String intent;
    @Column(name="entity_code", length=50)
    private String entityCode;
    @Column(name="created_at", nullable=false)
    private LocalDateTime createdAt;

    private static String $default$senderType() {
        return "USER";
    }

    private static LocalDateTime $default$createdAt() {
        return LocalDateTime.now();
    }

    public static ChatMessageBuilder builder() {
        return new ChatMessageBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public User getUser() {
        return this.user;
    }

    public String getSenderType() {
        return this.senderType;
    }

    public String getMessage() {
        return this.message;
    }

    public String getResponse() {
        return this.response;
    }

    public String getIntent() {
        return this.intent;
    }

    public String getEntityCode() {
        return this.entityCode;
    }

    public LocalDateTime getCreatedAt() {
        return this.createdAt;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public void setSenderType(String senderType) {
        this.senderType = senderType;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public void setResponse(String response) {
        this.response = response;
    }

    public void setIntent(String intent) {
        this.intent = intent;
    }

    public void setEntityCode(String entityCode) {
        this.entityCode = entityCode;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public ChatMessage() {
        this.senderType = ChatMessage.$default$senderType();
        this.createdAt = ChatMessage.$default$createdAt();
    }

    public ChatMessage(Long id, User user, String senderType, String message, String response, String intent, String entityCode, LocalDateTime createdAt) {
        this.id = id;
        this.user = user;
        this.senderType = senderType;
        this.message = message;
        this.response = response;
        this.intent = intent;
        this.entityCode = entityCode;
        this.createdAt = createdAt;
    }

    public static class ChatMessageBuilder {
        private Long id;
        private User user;
        private boolean senderType$set;
        private String senderType$value;
        private String message;
        private String response;
        private String intent;
        private String entityCode;
        private boolean createdAt$set;
        private LocalDateTime createdAt$value;

        ChatMessageBuilder() {
        }

        public ChatMessageBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public ChatMessageBuilder user(User user) {
            this.user = user;
            return this;
        }

        public ChatMessageBuilder senderType(String senderType) {
            this.senderType$value = senderType;
            this.senderType$set = true;
            return this;
        }

        public ChatMessageBuilder message(String message) {
            this.message = message;
            return this;
        }

        public ChatMessageBuilder response(String response) {
            this.response = response;
            return this;
        }

        public ChatMessageBuilder intent(String intent) {
            this.intent = intent;
            return this;
        }

        public ChatMessageBuilder entityCode(String entityCode) {
            this.entityCode = entityCode;
            return this;
        }

        public ChatMessageBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt$value = createdAt;
            this.createdAt$set = true;
            return this;
        }

        public ChatMessage build() {
            String senderType$value = this.senderType$value;
            if (!this.senderType$set) {
                senderType$value = ChatMessage.$default$senderType();
            }
            LocalDateTime createdAt$value = this.createdAt$value;
            if (!this.createdAt$set) {
                createdAt$value = ChatMessage.$default$createdAt();
            }
            return new ChatMessage(this.id, this.user, senderType$value, this.message, this.response, this.intent, this.entityCode, createdAt$value);
        }

        public String toString() {
            return "ChatMessage.ChatMessageBuilder(id=" + this.id + ", user=" + String.valueOf(this.user) + ", senderType$value=" + this.senderType$value + ", message=" + this.message + ", response=" + this.response + ", intent=" + this.intent + ", entityCode=" + this.entityCode + ", createdAt$value=" + String.valueOf(this.createdAt$value) + ")";
        }
    }
}

