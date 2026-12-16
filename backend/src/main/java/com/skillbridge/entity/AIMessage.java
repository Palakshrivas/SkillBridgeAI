package com.skillbridge.entity;

import com.skillbridge.entity.enums.MessageRole;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "ai_messages", indexes = {
        @Index(name = "idx_message_conversation", columnList = "conversation_id")
})
@Getter
@Setter
@NoArgsConstructor
public class AIMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conversation_id", nullable = false)
    private AIConversation conversation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MessageRole role;

    @Column(columnDefinition = "LONGTEXT", nullable = false)
    private String content;

    @Column(nullable = false)
    private boolean demo = false;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public AIMessage(AIConversation conversation, MessageRole role, String content, boolean demo) {
        this.conversation = conversation;
        this.role = role;
        this.content = content;
        this.demo = demo;
    }
}
