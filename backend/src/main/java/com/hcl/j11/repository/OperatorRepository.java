package com.hcl.j11.repository;

import com.hcl.j11.entity.Operator;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OperatorRepository extends JpaRepository<Operator, Long> {

    Optional<Operator> findByUser_UserId(Long userId);

    boolean existsByUser_UserId(Long userId);

    @EntityGraph(attributePaths = {"user"})
    List<Operator> findAllByOrderByOperatorIdAsc();

    @EntityGraph(attributePaths = {"user"})
    List<Operator> findByVerifiedOrderByOperatorIdAsc(boolean verified);

    long countByVerifiedTrue();
}
