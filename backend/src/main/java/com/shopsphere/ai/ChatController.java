package com.shopsphere.ai;

import com.shopsphere.common.ApiException;
import com.shopsphere.security.AuthUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
public class ChatController {
    private static final int MAX_MESSAGES_PER_MINUTE = 20;

    public record ChatRequest(@NotBlank(message = "Type a message first") @Size(max = 2000) String message,
                              List<ChatService.Turn> history) {}

    private final ChatService chatService;
    private final Map<String, Deque<Long>> recent = new ConcurrentHashMap<>();

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public ChatService.ChatResponse chat(@Valid @RequestBody ChatRequest req,
                                         @AuthenticationPrincipal AuthUser user,
                                         HttpServletRequest http) {
        rateLimit(clientIp(http));
        return chatService.chat(req.message(), req.history(), user);
    }

    /** Small per-IP limiter so a public chatbot cannot burn through your API credits. */
    private void rateLimit(String ip) {
        long now = System.currentTimeMillis();
        Deque<Long> q = recent.computeIfAbsent(ip, k -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && now - q.peekFirst() > 60_000) {
                q.pollFirst();
            }
            if (q.size() >= MAX_MESSAGES_PER_MINUTE) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "You're sending messages too fast. Please wait a minute.");
            }
            q.addLast(now);
        }
        if (recent.size() > 20_000) {
            recent.clear();
        }
    }

    private static String clientIp(HttpServletRequest req) {
        String forwarded = req.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return req.getRemoteAddr();
    }
}
