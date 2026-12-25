package com.cie.rental.controller;

import com.cie.rental.ai.AiService;
import com.cie.rental.common.Result;
import com.cie.rental.dto.ChatRequest;
import com.cie.rental.entity.ChatMessage;
import com.cie.rental.entity.ChatSession;
import com.cie.rental.entity.KbEntry;
import com.cie.rental.security.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 智能客服（AI）接口。
 */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiService aiService;

    @PostMapping("/chat")
    public Result<Map<String, Object>> chat(@Valid @RequestBody ChatRequest req) {
        return Result.ok(aiService.chat(SecurityUtils.currentUserId(), req));
    }

    @GetMapping("/sessions")
    public Result<List<ChatSession>> sessions() {
        return Result.ok(aiService.sessions(SecurityUtils.currentUserId()));
    }

    @GetMapping("/messages/{sessionId}")
    public Result<List<ChatMessage>> messages(@PathVariable Long sessionId) {
        return Result.ok(aiService.messages(sessionId, SecurityUtils.currentUserId()));
    }

    @GetMapping("/kb/list")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICE')")
    public Result<List<KbEntry>> kbList() {
        return Result.ok(aiService.kbList());
    }

    @PostMapping("/kb")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICE')")
    public Result<Void> kbSave(@RequestBody KbEntry entry) {
        aiService.kbSave(entry);
        return Result.ok();
    }

    @PutMapping("/kb")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICE')")
    public Result<Void> kbUpdate(@RequestBody KbEntry entry) {
        aiService.kbUpdate(entry);
        return Result.ok();
    }

    @DeleteMapping("/kb/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> kbDelete(@PathVariable Long id) {
        aiService.kbDelete(id);
        return Result.ok();
    }
}
