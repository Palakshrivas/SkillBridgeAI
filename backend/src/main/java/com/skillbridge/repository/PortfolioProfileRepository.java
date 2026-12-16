package com.skillbridge.repository;

import com.skillbridge.entity.PortfolioProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PortfolioProfileRepository extends JpaRepository<PortfolioProfile, Long> {
    Optional<PortfolioProfile> findBySlug(String slug);
    Optional<PortfolioProfile> findByStudentProfileId(Long studentProfileId);
}
