package com.localservicesfinder.common.repository;

import com.localservicesfinder.common.entity.Locality;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.List;

public interface LocalityRepository extends JpaRepository<Locality, Long> {
    Optional<Locality> findByNameIgnoreCase(String name);
    List<Locality> findAllByOrderByNameAsc();
    Page<Locality> findAllByOrderByNameAsc(Pageable pageable);
    List<Locality> findAllByActiveTrueOrderByNameAsc();
}
