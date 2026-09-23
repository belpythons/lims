package com.badak.laboratory.repository;

import com.badak.laboratory.model.Rack;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Akses data rak penyimpanan (R-A1, R-A2, ...). */
public interface RackRepository extends JpaRepository<Rack, Long> {

    Optional<Rack> findByRackCode(String rackCode);

    List<Rack> findAllByOrderByRackNameAsc();

    List<Rack> findByRoom(String room);
}
