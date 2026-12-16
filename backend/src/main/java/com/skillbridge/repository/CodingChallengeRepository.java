package com.skillbridge.repository;

import com.skillbridge.entity.CodingChallenge;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CodingChallengeRepository extends JpaRepository<CodingChallenge, Long> {
    Optional<CodingChallenge> findBySlug(String slug);
    List<CodingChallenge> findAllByOrderByIdAsc();
    List<CodingChallenge> findByCategoryIgnoreCase(String category);
    boolean existsBySlug(String slug);
}
