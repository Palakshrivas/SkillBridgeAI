package com.skillbridge.repository;

import com.skillbridge.entity.AIConversation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AIConversationRepository extends JpaRepository<AIConversation, Long> {
    List<AIConversation> findByStudentProfileIdOrderByUpdatedAtDesc(Long studentProfileId);
    Optional<AIConversation> findByIdAndStudentProfileId(Long id, Long studentProfileId);
    long countByStudentProfileId(Long studentProfileId);
}
