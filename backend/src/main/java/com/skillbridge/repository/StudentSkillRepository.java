package com.skillbridge.repository;

import com.skillbridge.entity.StudentSkill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentSkillRepository extends JpaRepository<StudentSkill, Long> {
    List<StudentSkill> findByStudentProfileId(Long studentProfileId);
    Optional<StudentSkill> findByStudentProfileIdAndSkillId(Long studentProfileId, Long skillId);
    Optional<StudentSkill> findByStudentProfileIdAndSkillNameIgnoreCase(Long studentProfileId, String skillName);
}
