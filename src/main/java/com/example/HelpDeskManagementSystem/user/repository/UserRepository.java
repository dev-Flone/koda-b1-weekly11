package com.example.HelpDeskManagementSystem.user.repository;


import com.example.HelpDeskManagementSystem.user.entity.UserEntity;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<UserEntity, Long>, JpaSpecificationExecutor<UserEntity> {

    Optional<UserEntity> findByUsername(String username);

    Optional<UserEntity> findByEmail(String email);

    Optional<UserEntity> findByEmployeeNumber(String employeeNumber);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByEmployeeNumber(String employeeNumber);

    boolean existsByUsernameAndIdNot(String username, Long id);

    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsByEmployeeNumberAndIdNot(String employeeNumber, Long id);

    @EntityGraph(attributePaths = "roles")
    Optional<UserEntity> findWithRolesById(Long id);

    @Query("""
                SELECT COUNT(DISTINCT u)
                FROM UserEntity u
                JOIN u.roles r
                WHERE r.code = :roleCode
                    AND u.active = true
            """)
    long countActiveUserWithRole(@Param("roleCode") String roleCode);

}
