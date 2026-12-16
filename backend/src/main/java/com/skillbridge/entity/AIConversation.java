package com.skillbridge.entity;

import com.skillbridge.entity.enums.MentorMode;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "ai_conversations", indexes = {
        @Index(name = "idx_conversation_student", columnList = "student_profile_id")
})
@Getter
@Setter
@NoArgsConstructor
public class AIConversation extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @Column(nullable = false, length = 200)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MentorMode mode = MentorMode.CHAT;

    @Column(name = "last_message_at")
    private java.time.Instant lastMessageAt;

    @Column(name = "is_demo", nullable = false)
    private boolean demo = false;

    @OneToMany(mappedBy = "conversation", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<AIMessage> messages = new ArrayList<>();
}
