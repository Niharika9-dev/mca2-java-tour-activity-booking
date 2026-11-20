package com.hcl.j11.repository;

import com.hcl.j11.entity.User;
import com.hcl.j11.entity.enums.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findByRoleOrderByFullNameAsc(UserRole role);

    long countByRole(UserRole role);
}
