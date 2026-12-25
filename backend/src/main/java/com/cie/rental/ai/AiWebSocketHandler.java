package com.cie.rental.ai;

import com.cie.rental.common.BizException;
import com.cie.rental.dto.ChatRequest;
import com.cie.rental.entity.SysUser;
import com.cie.rental.security.LoginUser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.HashMap;
import java.util.Map;

/**
 * 智能客服 WebSocket 处理器：接收用户问题，流式返回大模型增量内容。
 * 客户端消息：{"sessionId": 可空, "message": "..."}
 * 服务端事件：connected / meta / chunk / done / error
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiWebSocketHandler extends TextWebSocketHandler {

    private final AiService aiService;
    private final ObjectMapper objectMapper;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        send(session, Map.of("type", "connected"));
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        Object uid = session.getAttributes().get("userId");
        if (!(uid instanceof Long userId)) {
            sendError(session, 401, "未登录或登录已过期");
            return;
        }
        ChatRequest req = new ChatRequest();
        try {
            JsonNode node = objectMapper.readTree(message.getPayload());
            if (node.hasNonNull("sessionId")) {
                req.setSessionId(node.get("sessionId").asLong());
            }
            String text = node.hasNonNull("message") ? node.get("message").asText() : "";
            if (text.isBlank()) {
                sendError(session, 400, "消息不能为空");
                return;
            }
            req.setMessage(text.trim());
        } catch (Exception e) {
            sendError(session, 400, "消息格式不正确");
            return;
        }

        String username = String.valueOf(session.getAttributes().getOrDefault("username", ""));
        String role = String.valueOf(session.getAttributes().getOrDefault("role", "USER"));
        SysUser user = new SysUser();
        user.setId(userId);
        user.setUsername(username);
        user.setRole(role);
        LoginUser loginUser = new LoginUser(user);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(loginUser, null, loginUser.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
        try {
            Map<String, Object> result = aiService.chatStream(userId, req,
                    delta -> send(session, Map.of("type", "chunk", "content", delta)),
                    meta -> {
                        Map<String, Object> payload = new HashMap<>(meta);
                        payload.put("type", "meta");
                        send(session, payload);
                    });
            Map<String, Object> done = new HashMap<>();
            done.put("type", "done");
            done.put("sessionId", result.get("sessionId"));
            done.put("sessionNo", result.get("sessionNo"));
            done.put("intent", result.get("intent"));
            done.put("content", result.get("reply"));
            send(session, done);
        } catch (BizException e) {
            sendError(session, e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("WebSocket 智能客服处理失败", e);
            sendError(session, 500, "智能客服暂时不可用，请稍后重试");
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void send(WebSocketSession session, Map<String, Object> payload) {
        if (!session.isOpen()) {
            return;
        }
        try {
            String json = objectMapper.writeValueAsString(payload);
            synchronized (session) {
                session.sendMessage(new TextMessage(json));
            }
        } catch (Exception e) {
            log.warn("WebSocket 消息发送失败: {}", e.getMessage());
        }
    }

    private void sendError(WebSocketSession session, int code, String message) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("type", "error");
        payload.put("code", code);
        payload.put("message", message);
        send(session, payload);
    }
}
