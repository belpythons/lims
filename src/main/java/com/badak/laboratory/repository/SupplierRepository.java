package com.badak.laboratory.repository;

import com.badak.laboratory.model.Supplier;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Akses data pemasok / partner (SUP-MRK, SUP-SIG, ...). */
public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    List<Supplier> findAllByOrderBySupplierNameAsc();

    Optional<Supplier> findBySupplierCode(String supplierCode);
}
