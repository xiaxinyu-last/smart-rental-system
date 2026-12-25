package com.cie.rental.ai;

import com.cie.rental.security.JwtUtil;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

/**
 * WebSocket 握手鉴权：从查询参数 token（或 Authorization 头）解析 JWT 并写入会话属性。
 */
@Component
@RequiredArgsConstructor
public class AiWebSocketHandshakeInterceptor implements HandshakeInterceptor {

    private final JwtUtil jwtUtil;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        try {
            String token = UriComponentsBuilder.fromUri(request.getURI()).build()
                    .getQueryParams().getFirst("token");
            if (token == null || token.isBlank()) {
                String authorization = request.getHeaders().getFirst("Authorization");
                if (authorization != null && authorization.startsWith("Bearer ")) {
                    token = authorization.substring(7);
                }
            }
            if (token == null || token.isBlank()) {
                return false;
            }
            Claims claims = jwtUtil.parseToken(token);
            attributes.put("userId", Long.parseLong(claims.getSubject()));
            attributes.put("username", claims.get("username", String.class));
            attributes.put("role", claims.get("role", String.class));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
    }
}
