package com.localservicesfinder.provider.repository;

import com.localservicesfinder.provider.entity.Provider;
import com.localservicesfinder.provider.entity.ProviderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;

public interface ProviderRepository extends JpaRepository<Provider, Long>, JpaSpecificationExecutor<Provider> {
    Optional<Provider> findByUserId(Long userId);
    Optional<Provider> findByIdAndStatus(Long id, ProviderStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Provider p where p.user.id = :userId")
    Optional<Provider> lockByUserId(@Param("userId") Long userId);
    List<Provider> findByStatus(ProviderStatus status);

    @EntityGraph(attributePaths = {"user", "category", "locality"})
    List<Provider> findByStatusOrderByCreatedAtAsc(ProviderStatus status);
    @EntityGraph(attributePaths = {"user", "category", "locality"})
    Page<Provider> findByStatusOrderByCreatedAtAsc(ProviderStatus status, Pageable pageable);

    boolean existsByLocalityId(Long localityId);

    @EntityGraph(attributePaths = {"user", "category", "locality"})
    Optional<Provider> findWithAdminDetailsById(Long id);

    @EntityGraph(attributePaths = {"user", "category", "locality", "skills"})
    List<Provider> findAllByIdIn(List<Long> ids);

    List<Provider> findAllByUserIdIn(List<Long> userIds);

    @Query("""
        select distinct p from Provider p
        join fetch p.user
        join fetch p.category
        join fetch p.locality
        left join fetch p.skills
        where p.user.id = :userId
        """)
    Optional<Provider> findWithDetailsByUserId(@Param("userId") Long userId);

    @Query("""
        select distinct p from Provider p
        join fetch p.user
        join fetch p.category
        join fetch p.locality
        left join fetch p.skills
        where p.id = :id
        """)
    Optional<Provider> findWithDetailsById(@Param("id") Long id);
}
