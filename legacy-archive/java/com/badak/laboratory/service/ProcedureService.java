/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.service;

import com.badak.laboratory.model.Procedure;
import com.badak.laboratory.repository.ProcedureRepository;
import com.badak.laboratory.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProcedureService {
    private final ProcedureRepository procedureRepository;
    private final UserRepository userRepository;

    public ProcedureService(ProcedureRepository procedureRepository, UserRepository userRepository) {
        this.procedureRepository = procedureRepository;
        this.userRepository = userRepository;
    }

    public List<Procedure> findAllActive() {
        return this.procedureRepository.findByIsActiveTrueOrderByTitleAsc();
    }

    public List<Procedure> findByType(Procedure.DocType docType) {
        return this.procedureRepository.findByDocType(docType);
    }

    public Optional<Procedure> findById(Long id) {
        return this.procedureRepository.findById(id);
    }

    public List<Procedure> search(String title) {
        return this.procedureRepository.findByTitleContainingIgnoreCase(title);
    }

    @Transactional
    public Procedure save(Procedure procedure, Long userId) {
        procedure.setCreatedBy(this.userRepository.findById(userId).orElse(null));
        return this.procedureRepository.save(procedure);
    }

    @Transactional
    public Procedure update(Long id, Procedure updated) {
        Procedure p = (Procedure)this.procedureRepository.findById(id).orElseThrow(() -> new RuntimeException("Procedure tidak ditemukan"));
        p.setTitle(updated.getTitle());
        p.setDocType(updated.getDocType());
        p.setRevision(updated.getRevision());
        p.setEffectiveDate(updated.getEffectiveDate());
        p.setReviewDate(updated.getReviewDate());
        p.setDescription(updated.getDescription());
        p.setFilePath(updated.getFilePath());
        p.setActive(updated.isActive());
        return this.procedureRepository.save(p);
    }

    @Transactional
    public void delete(Long id) {
        this.procedureRepository.deleteById(id);
    }
}

