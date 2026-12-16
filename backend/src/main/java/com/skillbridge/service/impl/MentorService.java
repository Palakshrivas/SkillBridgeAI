package com.skillbridge.service.impl;

import com.skillbridge.dto.MentorDtos;
import com.skillbridge.dto.SkillDtos;
import com.skillbridge.entity.AIConversation;
import com.skillbridge.entity.AIMessage;
import com.skillbridge.entity.StudentProfile;
import com.skillbridge.entity.enums.MentorMode;
import com.skillbridge.entity.enums.MessageRole;
import com.skillbridge.exception.ApiException;
import com.skillbridge.integration.ai.AiChatMessage;
import com.skillbridge.integration.ai.AiResult;
import com.skillbridge.integration.ai.AiService;
import com.skillbridge.repository.AIConversationRepository;
import com.skillbridge.repository.AIMessageRepository;
import com.skillbridge.security.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** CORE INNOVATION 2 — AI Coding Mentor (Explain / Debug / Hints / Improve / Chat). */
@Service
public class MentorService {

    private final AIConversationRepository conversationRepository;
    private final AIMessageRepository messageRepository;
    private final AiService aiService;
    private final DemoMentorEngine demoEngine;
    private final SkillGapService skillGapService;
    private final RateLimitService rateLimitService;
    private final ActivityTracker activityTracker;
    private final CurrentUserService currentUserService;

    public MentorService(AIConversationRepository conversationRepository, AIMessageRepository messageRepository,
                         AiService aiService, DemoMentorEngine demoEngine, SkillGapService skillGapService,
                         RateLimitService rateLimitService, ActivityTracker activityTracker, CurrentUserService currentUserService) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.aiService = aiService;
        this.demoEngine = demoEngine;
        this.skillGapService = skillGapService;
        this.rateLimitService = rateLimitService;
        this.activityTracker = activityTracker;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public MentorDtos.ConversationDetail create(MentorDtos.CreateConversationRequest request) {
        StudentProfile profile = currentUserService.student();
        rateLimitService.check("ai:mentor:" + profile.getUser().getEmail(), 20, 60);

        AIConversation conversation = new AIConversation();
        conversation.setStudentProfile(profile);
        conversation.setMode(request.mode());
        conversation.setTitle(resolveTitle(request));
        conversation.setDemo(!aiService.isLive());
        conversation.setLastMessageAt(Instant.now());
        conversation = conversationRepository.save(conversation);

        boolean hasCode = request.code() != null && !request.code().isBlank();
        boolean hasTopic = request.topic() != null && !request.topic().isBlank();
        if (hasCode || hasTopic) {
            String userText = initialUserText(request.mode(), request.topic(), hasCode);
            AIMessage userMessage = messageRepository.save(new AIMessage(conversation, MessageRole.USER, userText, false));
            conversation.getMessages().add(userMessage);
            AiResult reply = generateReply(conversation, profile, request.mode(), userText, request.code(), request.language());
            AIMessage assistantMessage = messageRepository.save(new AIMessage(conversation, MessageRole.ASSISTANT, reply.content(), reply.demo()));
            conversation.getMessages().add(assistantMessage);
            conversation.setDemo(reply.demo());
            conversation.setLastMessageAt(Instant.now());
            conversationRepository.save(conversation);
            activityTracker.touch(profile);
        }
        return toDetail(profile, conversation);
    }

    /**
     * Deterministic, clearly-labelled demo conversation used by the demo-data seeder.
     * It never calls the live AI provider, so seeded sample data stays reproducible and flagged as demo.
     */
    @Transactional
    public MentorDtos.ConversationDetail seedDemoConversation(StudentProfile profile, MentorMode mode, String title,
                                                              String topic, String code, String language) {
        AIConversation conversation = new AIConversation();
        conversation.setStudentProfile(profile);
        conversation.setMode(mode);
        conversation.setTitle(title);
        conversation.setDemo(true);
        conversation.setLastMessageAt(Instant.now());
        conversation = conversationRepository.save(conversation);

        String userText = initialUserText(mode, topic, code != null && !code.isBlank());
        AIMessage userMessage = messageRepository.save(new AIMessage(conversation, MessageRole.USER, userText, false));
        conversation.getMessages().add(userMessage);

        String reply = demoEngine.respond(mode, topic == null ? "" : topic, code, language, skillGapService.skillScores(profile));
        AIMessage assistantMessage = messageRepository.save(new AIMessage(conversation, MessageRole.ASSISTANT, reply, true));
        conversation.getMessages().add(assistantMessage);

        conversation.setLastMessageAt(Instant.now());
        conversationRepository.save(conversation);
        return toDetail(profile, conversation);
    }

    @Transactional(readOnly = true)
    public List<MentorDtos.ConversationSummary> list() {
        StudentProfile profile = currentUserService.student();
        return conversationRepository.findByStudentProfileIdOrderByUpdatedAtDesc(profile.getId()).stream()
                .map(c -> {
                    List<AIMessage> messages = c.getMessages();
                    String preview = messages.isEmpty() ? "No messages yet"
                            : truncate(messages.get(messages.size() - 1).getContent().replaceAll("[#*`>\\n]+", " ").trim(), 110);
                    return new MentorDtos.ConversationSummary(c.getId(), c.getTitle(), c.getMode().name(), c.isDemo(),
                            c.getLastMessageAt(), c.getCreatedAt(), messages.size(), preview);
                }).toList();
    }

    @Transactional(readOnly = true)
    public MentorDtos.ConversationDetail get(Long id) {
        StudentProfile profile = currentUserService.student();
        AIConversation conversation = conversationRepository.findByIdAndStudentProfileId(id, profile.getId())
                .orElseThrow(() -> ApiException.notFound("Conversation not found"));
        return toDetail(profile, conversation);
    }

    @Transactional
    public MentorDtos.MentorReply sendMessage(Long id, MentorDtos.SendMessageRequest request) {
        StudentProfile profile = currentUserService.student();
        AIConversation conversation = conversationRepository.findByIdAndStudentProfileId(id, profile.getId())
                .orElseThrow(() -> ApiException.notFound("Conversation not found"));
        rateLimitService.check("ai:mentor:" + profile.getUser().getEmail(), 20, 60);

        boolean hasCode = request.code() != null && !request.code().isBlank();
        String storedUserContent = request.content() + (hasCode ? "\n\n```" + (request.language() == null ? "" : request.language()) + "\n" + request.code() + "\n```" : "");
        AIMessage userMessage = messageRepository.save(new AIMessage(conversation, MessageRole.USER, storedUserContent, false));
        conversation.getMessages().add(userMessage);

        AiResult reply = generateReply(conversation, profile, conversation.getMode(), request.content(), request.code(), request.language());
        AIMessage assistantMessage = messageRepository.save(new AIMessage(conversation, MessageRole.ASSISTANT, reply.content(), reply.demo()));
        conversation.getMessages().add(assistantMessage);

        conversation.setLastMessageAt(Instant.now());
        conversation.setDemo(reply.demo());
        conversationRepository.save(conversation);
        activityTracker.touch(profile);

        return new MentorDtos.MentorReply(conversation.getId(), toMessageDto(userMessage), toMessageDto(assistantMessage),
                reply.demo(), reply.notice(), followUps(conversation.getMode()));
    }

    @Transactional
    public void delete(Long id) {
        StudentProfile profile = currentUserService.student();
        AIConversation conversation = conversationRepository.findByIdAndStudentProfileId(id, profile.getId())
                .orElseThrow(() -> ApiException.notFound("Conversation not found"));
        conversationRepository.delete(conversation);
    }

    // ------------------------------------------------------------------ internals

    private AiResult generateReply(AIConversation conversation, StudentProfile profile, MentorMode mode,
                                   String userText, String code, String language) {
        List<SkillDtos.SkillScoreDto> skills = skillGapService.skillScores(profile);
        String systemPrompt = buildSystemPrompt(mode, profile, skills);
        String effectiveLanguage = language == null || language.isBlank() ? "java" : language;
        String userContent = userText + (code != null && !code.isBlank()
                ? "\n\nSubmitted code (" + effectiveLanguage + "):\n```" + effectiveLanguage + "\n" + code + "\n```" : "");

        List<AiChatMessage> history = new ArrayList<>();
        List<AIMessage> all = conversation.getMessages();
        int from = Math.max(0, all.size() - 12);
        for (int i = from; i < all.size(); i++) {
            AIMessage m = all.get(i);
            if (m.getRole() == MessageRole.USER) {
                history.add(AiChatMessage.user(m.getContent()));
            } else if (m.getRole() == MessageRole.ASSISTANT) {
                history.add(AiChatMessage.assistant(m.getContent()));
            }
        }
        // If the latest message is already the current user turn (saved before calling), avoid duplicating it.
        if (!history.isEmpty() && history.get(history.size() - 1).role().equals("user")
                && (all.get(all.size() - 1).getContent().startsWith(userText)
                || all.get(all.size() - 1).getContent().equals(userText))) {
            history.remove(history.size() - 1);
        }
        history.add(AiChatMessage.user(userContent));

        String fallback = demoEngine.respond(mode, userText, code, language, skills);
        return aiService.complete(systemPrompt, history, 0.4, 1400, () -> fallback);
    }

    private String buildSystemPrompt(MentorMode mode, StudentProfile profile, List<SkillDtos.SkillScoreDto> skills) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are SkillBridge AI Coding Mentor: a senior Java full-stack engineer and patient teacher. ")
                .append("Your goal is to help students become independent problem solvers, not to hand out copy-paste answers.\n\n");
        sb.append("Guidelines:\n")
                .append("- Be accurate, concrete and concise. Use Markdown with short code blocks where useful.\n")
                .append("- Prefer Java examples unless the student's code uses another language.\n")
                .append("- State time/space complexity when discussing algorithms.\n")
                .append("- Never invent facts about the student's code or profile; use only what is provided.\n\n");
        sb.append("Student profile (evidence from real assessments and submissions):\n")
                .append("- Name: ").append(profile.getDisplayName()).append("\n")
                .append("- Career goal: ").append(profile.getCareerGoal() == null ? "not specified" : profile.getCareerGoal()).append("\n");
        List<SkillDtos.SkillScoreDto> weak = skills.stream()
                .filter(s -> (s.theoryEvidence() > 0 || s.practicalEvidence() > 0) && !"STRONG".equals(s.status()))
                .sorted((a, b) -> Double.compare(a.practicalScore(), b.practicalScore())).limit(4).toList();
        List<SkillDtos.SkillScoreDto> strong = skills.stream()
                .filter(s -> "STRONG".equals(s.status())).limit(3).toList();
        sb.append("- Weakest evidence-backed skills: ")
                .append(weak.isEmpty() ? "no assessment data yet" : weak.stream()
                        .map(s -> s.name() + " (theory " + s.theoryScore() + ", practical " + s.practicalScore() + ", gap " + s.gap() + ")")
                        .reduce((a, b) -> a + "; " + b).orElse("")).append("\n");
        sb.append("- Strongest skills: ")
                .append(strong.isEmpty() ? "none verified yet" : strong.stream().map(SkillDtos.SkillScoreDto::name).reduce((a, b) -> a + ", " + b).orElse("")).append("\n");
        sb.append("- How to adapt: for skills where theory is much higher than practice, explain the concept briefly then focus on implementation steps; ")
                .append("for weak practical skills give smaller examples and beginner-level hints first.\n\n");
        sb.append("Current mode: ").append(mode.name()).append(" — ").append(switch (mode) {
            case EXPLAIN -> "Explain the submitted code line by line, then summarise what it does, its time/space complexity and one improvement.";
            case DEBUG -> "Identify syntax errors, logical mistakes and runtime risks in the submitted code. Explain root causes and how to verify each fix. Show only minimal corrected snippets, not a full rewrite.";
            case HINTS -> "Provide progressive hints (at least three levels: gentle -> specific -> near-solution guidance) WITHOUT revealing the complete solution or writing the full final code. End by asking the student to try the next step.";
            case IMPROVE -> "Suggest improvements to structure, readability, naming, error handling, performance, complexity and security. Show small before/after snippets where helpful.";
            case CHAT -> "Answer the student's question as a mentor and end with one short question that checks their understanding.";
        });
        return sb.toString();
    }

    private String initialUserText(MentorMode mode, String topic, boolean hasCode) {
        String t = topic == null ? "" : topic.trim();
        return switch (mode) {
            case EXPLAIN -> hasCode ? (t.isBlank() ? "Please explain this code line by line." : t) : "Please explain: " + t;
            case DEBUG -> hasCode ? (t.isBlank() ? "Find the bug in this code and explain the root cause." : t) : "I need help debugging: " + t;
            case HINTS -> hasCode ? (t.isBlank() ? "Give me progressive hints for this problem without revealing the solution." : t) : t;
            case IMPROVE -> hasCode ? (t.isBlank() ? "Review this code and suggest improvements." : t) : "How can I improve: " + t;
            case CHAT -> t.isBlank() ? (hasCode ? "Have a look at my code and help me understand it." : "Hi, I have a coding question.") : t;
        };
    }

    private String resolveTitle(MentorDtos.CreateConversationRequest request) {
        if (request.title() != null && !request.title().isBlank()) {
            return truncate(request.title().trim(), 190);
        }
        String topic = request.topic() == null ? "" : request.topic().trim();
        String label = switch (request.mode()) {
            case EXPLAIN -> "Explain my code";
            case DEBUG -> "Find my bug";
            case HINTS -> "Hints";
            case IMPROVE -> "Improve my code";
            case CHAT -> "Mentor chat";
        };
        return topic.isBlank() ? label : truncate(label + ": " + topic, 190);
    }

    private List<String> followUps(MentorMode mode) {
        return switch (mode) {
            case EXPLAIN -> List.of("Explain the time complexity", "Show a simpler example", "What should I improve first?");
            case DEBUG -> List.of("What is the root cause?", "How do I test my fix?", "Show the corrected loop only");
            case HINTS -> List.of("Give me the next hint", "I tried Hint 1, here is my attempt", "Show a small example");
            case IMPROVE -> List.of("Improve naming", "Analyse time and space complexity", "Check for security issues");
            case CHAT -> List.of("Explain with a Java example", "Give me a practice question", "What should I learn next?");
        };
    }

    private MentorDtos.ConversationDetail toDetail(StudentProfile profile, AIConversation conversation) {
        List<MentorDtos.MessageDto> messages = conversation.getMessages().stream().map(this::toMessageDto).toList();
        return new MentorDtos.ConversationDetail(conversation.getId(), conversation.getTitle(), conversation.getMode().name(),
                conversation.isDemo(), aiService.isLive(), conversation.getCreatedAt(), conversation.getUpdatedAt(), messages);
    }

    private MentorDtos.MessageDto toMessageDto(AIMessage m) {
        return new MentorDtos.MessageDto(m.getId(), m.getRole().name(), m.getContent(), m.isDemo(), m.getCreatedAt());
    }

    private static String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max - 1) + "…";
    }
}
