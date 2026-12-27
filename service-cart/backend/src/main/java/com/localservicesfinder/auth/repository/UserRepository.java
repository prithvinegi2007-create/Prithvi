package com.localservicesfinder.auth.repository;

import com.localservicesfinder.auth.entity.User;
import com.localservicesfinder.auth.entity.UserRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;
import jakarta.persistence.LockModeType;

public interface UserRepository extends JpaRepository<User, Long> {
    List<User> findAllByEmailStartingWithIgnoreCase(String prefix);
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByRole(UserRole role);
    Page<User> findAllByOrderByIdDesc(Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> lockById(@Param("id") Long id);

    @Query("select u from User u left join fetch u.locality where u.id = :id")
    Optional<User> findWithLocalityById(@Param("id") Long id);
    boolean existsByLocalityId(Long localityId);

    @Query("select u.blocked from User u where u.id = :id")
    Optional<Boolean> findBlockedById(@Param("id") Long id);
}




