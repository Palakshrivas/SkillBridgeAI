package com.skillbridge.repository;

import com.skillbridge.entity.AIMessage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AIMessageRepository extends JpaRepository<AIMessage, Long> {
}
