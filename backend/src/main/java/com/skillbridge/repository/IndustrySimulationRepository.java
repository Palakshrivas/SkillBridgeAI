package com.skillbridge.repository;

import com.skillbridge.entity.IndustrySimulation;
import com.skillbridge.entity.enums.SimulationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IndustrySimulationRepository extends JpaRepository<IndustrySimulation, Long> {
    List<IndustrySimulation> findByStudentProfileIsNullOrderByIdAsc();
    List<IndustrySimulation> findByStudentProfileIdOrderByCreatedAtDesc(Long studentProfileId);
    Optional<IndustrySimulation> findByIdAndStudentProfileId(Long id, Long studentProfileId);
    long countByStudentProfileIdAndStatus(Long studentProfileId, SimulationStatus status);
}
