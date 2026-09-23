package com.badak.laboratory.repository;

import com.badak.laboratory.model.Category;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Akses data kategori barang (Bahan Kimia, Glassware, ...). */
public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findAllByOrderByNameAsc();

    Optional<Category> findByName(String name);
}
