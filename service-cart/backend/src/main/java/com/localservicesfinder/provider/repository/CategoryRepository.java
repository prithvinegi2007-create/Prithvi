package com.localservicesfinder.provider.repository;

import com.localservicesfinder.provider.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    Optional<Category> findByNameEnIgnoreCase(String nameEn);
    Optional<Category> findByNameHiIgnoreCase(String nameHi);
    List<Category> findAllByOrderByNameEnAsc();
    Page<Category> findAllByOrderByNameEnAsc(Pageable pageable);
    List<Category> findAllByActiveTrueOrderByNameEnAsc();
}
