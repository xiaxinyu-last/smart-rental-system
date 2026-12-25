package com.cie.rental.ai;

import com.cie.rental.config.AiProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * 可选的大模型客户端（OpenAI 兼容 /chat/completions，默认适配 DeepSeek）。
 * 未配置、key 为空或调用失败时返回 null，由上层降级为规则/RAG 应答。
 */
@Slf4j
@Component
public class LlmClient {

    private final AiProperties props;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public LlmClient(AiProperties props) {
        this.props = props;
    }

    /**
     * 是否真正可用：enabled 且 base-url 与 api-key 均非空。
     * 这样 key 未填时不会发出注定失败的请求，直接走本地降级。
     */
    public boolean isAvailable() {
        return props.isEnabled()
                && props.getBaseUrl() != null && !props.getBaseUrl().isBlank()
                && props.getApiKey() != null && !props.getApiKey().isBlank();
    }

    public String chat(String systemPrompt, List<Map<String, String>> messages) {
        if (!isAvailable()) {
            return null;
        }
        try {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(10_000);
            factory.setReadTimeout(90_000);
            RestClient client = RestClient.builder().requestFactory(factory).build();

            List<Map<String, String>> msgs = new ArrayList<>();
            if (systemPrompt != null && !systemPrompt.isBlank()) {
                msgs.add(Map.of("role", "system", "content", systemPrompt));
            }
            if (messages != null) {
                msgs.addAll(messages);
            }

            Map<String, Object> body = Map.of(
                    "model", props.getModel() == null || props.getModel().isBlank() ? "deepseek-chat" : props.getModel(),
                    "temperature", 0.7,
                    "messages", msgs
            );
            Map<?, ?> resp = client.post()
                    .uri(resolveUrl())
                    .header("Authorization", "Bearer " + props.getApiKey())
                    .header("Content-Type", "application/json")
                    .body(body)
                    .retrieve()
                    .body(Map.class);
            if (resp != null && resp.get("choices") instanceof List<?> choices && !choices.isEmpty()) {
                Map<?, ?> first = (Map<?, ?>) choices.get(0);
                Map<?, ?> msg = (Map<?, ?>) first.get("message");
                if (msg != null && msg.get("content") != null) {
                    return msg.get("content").toString().trim();
                }
            }
        } catch (Exception e) {
            log.warn("LLM 调用失败，降级为本地规则应答: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 流式调用大模型（OpenAI 兼容 SSE，stream=true）。
     * 每收到一段 delta.content 就回调 onDelta；返回完整回答；失败返回 null 由上层降级。
     */
    public String streamChat(String systemPrompt, List<Map<String, String>> messages, Consumer<String> onDelta) {
        if (!isAvailable()) {
            return null;
        }
        StringBuilder full = new StringBuilder();
        try {
            List<Map<String, String>> msgs = new ArrayList<>();
            if (systemPrompt != null && !systemPrompt.isBlank()) {
                msgs.add(Map.of("role", "system", "content", systemPrompt));
            }
            if (messages != null) {
                msgs.addAll(messages);
            }
            Map<String, Object> body = Map.of(
                    "model", props.getModel() == null || props.getModel().isBlank() ? "deepseek-chat" : props.getModel(),
                    "temperature", 0.7,
                    "stream", true,
                    "messages", msgs
            );
            String json = objectMapper.writeValueAsString(body);
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();
            HttpRequest request = HttpRequest.newBuilder(URI.create(resolveUrl()))
                    .timeout(Duration.ofSeconds(90))
                    .header("Authorization", "Bearer " + props.getApiKey())
                    .header("Content-Type", "application/json")
                    .header("Accept", "text/event-stream")
                    .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<Stream<String>> response = client.send(request, HttpResponse.BodyHandlers.ofLines());
            if (response.statusCode() != 200) {
                String error = response.body().limit(20).collect(java.util.stream.Collectors.joining("\n"));
                log.warn("LLM 流式调用失败 HTTP {}: {}", response.statusCode(), error);
                return null;
            }
            try (Stream<String> lines = response.body()) {
                for (var it = lines.iterator(); it.hasNext(); ) {
                    String line = it.next();
                    if (line == null || line.isBlank() || !line.startsWith("data:")) {
                        continue;
                    }
                    String data = line.substring(5).trim();
                    if ("[DONE]".equals(data)) {
                        break;
                    }
                    JsonNode node = objectMapper.readTree(data);
                    JsonNode content = node.path("choices").path(0).path("delta").path("content");
                    if (content.isTextual() && !content.asText().isEmpty()) {
                        String delta = content.asText();
                        full.append(delta);
                        if (onDelta != null) {
                            onDelta.accept(delta);
                        }
                    }
                }
            }
            if (full.length() == 0) {
                log.warn("LLM 流式调用未返回内容，降级为本地规则应答");
                return null;
            }
            return full.toString().trim();
        } catch (Exception e) {
            log.warn("LLM 流式调用失败，降级为本地规则应答: {}", e.getMessage());
            if (full.length() > 0) {
                return full.toString() + "\n\n（回答流式传输中断，请重试）";
            }
            return null;
        }
    }

    /**
     * base-url 兼容两种写法：带或不带 /chat/completions（如 https://api.deepseek.com 或 https://api.deepseek.com/v1）。
     */
    private String resolveUrl() {
        String url = props.getBaseUrl().trim();
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        if (!url.endsWith("/chat/completions")) {
            url = url + "/chat/completions";
        }
        return url;
    }
}
