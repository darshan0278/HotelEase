package com.hotelease.repository;

import com.hotelease.entity.User;
import com.hotelease.entity.Role;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    Optional<User> findByIdAndRole(Long id, Role role);

    @Query("""
            select user from User user
            where user.role = :role and (
                lower(user.fullName) like lower(concat('%', :search, '%'))
                or lower(user.email) like lower(concat('%', :search, '%'))
            )
            """)
    Page<User> searchByRole(@Param("role") Role role, @Param("search") String search, Pageable pageable);
    boolean existsByEmail(String email);
    List<User> findByRole(com.hotelease.entity.Role role);
    Page<User> findByRole(com.hotelease.entity.Role role, Pageable pageable);
    long countByRole(com.hotelease.entity.Role role);
    Optional<User> findByEmailAndIsActiveTrue(String email);
}