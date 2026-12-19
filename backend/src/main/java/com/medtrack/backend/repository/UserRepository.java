package com.medtrack.backend.repository;

import com.medtrack.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    List<User> findByRole(String role);

    @Query("""
        SELECT u FROM User u
        WHERE u.role = 'PATIENT'
        AND (:name IS NULL OR LOWER(u.name) LIKE LOWER(CONCAT('%', :name, '%')))
        AND (:village IS NULL OR LOWER(u.village) LIKE LOWER(CONCAT('%', :village, '%')))
        AND (:disease IS NULL OR LOWER(u.disease) LIKE LOWER(CONCAT('%', :disease, '%')))
    """)
    List<User> searchPatients(
            @Param("name") String name,
            @Param("village") String village,
            @Param("disease") String disease
    );
}