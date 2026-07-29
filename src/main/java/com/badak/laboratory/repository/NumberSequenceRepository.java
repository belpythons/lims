package com.badak.laboratory.repository;

import com.badak.laboratory.model.NumberSequence;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NumberSequenceRepository
extends JpaRepository<NumberSequence, Long> {

    /**
     * Ambil baris sequence dengan PESSIMISTIC WRITE lock (SELECT ... FOR UPDATE)
     * agar penambahan angka berjalan aman dari duplikasi saat submit bersamaan.
     * Harus dipanggil di dalam @Transactional.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from NumberSequence s where s.sequenceGroup = :grp and s.periodYear = :year and s.periodMonth = :month")
    Optional<NumberSequence> lockByGroupPeriod(@Param("grp") String grp,
                                               @Param("year") int year,
                                               @Param("month") int month);

    Optional<NumberSequence> findBySequenceGroupAndPeriodYearAndPeriodMonth(String sequenceGroup, int periodYear, int periodMonth);
}
