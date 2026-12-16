package com.skillbridge.controller;

import com.skillbridge.dto.MentorDtos;
import com.skillbridge.service.impl.MentorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/mentor")
@Tag(name = "AI Coding Mentor", description = "CORE INNOVATION 2 — Explain, Debug, Hints, Improve and Chat modes with persisted history")
public class MentorController {

    private final MentorService mentorService;

    public MentorController(MentorService mentorService) {
        this.mentorService = mentorService;
    }

    @GetMapping("/conversations")
    @Operation(summary = "List my mentor conversations")
    public List<MentorDtos.ConversationSummary> list() {
        return mentorService.list();
    }

    @PostMapping("/conversations")
    @Operation(summary = "Create a conversation; if code or a topic is supplied the mentor replies immediately")
    public ResponseEntity<MentorDtos.ConversationDetail> create(@Valid @RequestBody MentorDtos.CreateConversationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mentorService.create(request));
    }

    @GetMapping("/conversations/{id}")
    @Operation(summary = "Get a conversation with its messages")
    public MentorDtos.ConversationDetail get(@PathVariable Long id) {
        return mentorService.get(id);
    }

    @PostMapping("/conversations/{id}/messages")
    @Operation(summary = "Send a message and receive a mentor reply (live AI or clearly-labelled demo mode)")
    public MentorDtos.MentorReply send(@PathVariable Long id, @Valid @RequestBody MentorDtos.SendMessageRequest request) {
        return mentorService.sendMessage(id, request);
    }

    @DeleteMapping("/conversations/{id}")
    @Operation(summary = "Delete a conversation")
    public Map<String, String> delete(@PathVariable Long id) {
        mentorService.delete(id);
        return Map.of("message", "Conversation deleted");
    }
}
