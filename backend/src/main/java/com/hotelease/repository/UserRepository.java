package com.hotelease.repository;

import com.hotelease.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    List<User> findByRole(com.hotelease.entity.Role role);
    Page<User> findByRole(com.hotelease.entity.Role role, Pageable pageable);
    long countByRole(com.hotelease.entity.Role role);
    Optional<User> findByEmailAndIsActiveTrue(String email);
}