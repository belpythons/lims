/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.repository;

import com.badak.laboratory.model.ChatMessage;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatMessageRepository
extends JpaRepository<ChatMessage, Long> {
    public List<ChatMessage> findByUserIdOrderByCreatedAtDesc(Long var1);

    public Page<ChatMessage> findByUserIdOrderByCreatedAtDesc(Long var1, Pageable var2);
}

