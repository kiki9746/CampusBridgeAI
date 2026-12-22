package com.example.whucs_mentorguide.ai.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** OpenAI 兼容协议的统一 HTTP 客户端，供多个 Provider 复用 */
@Component
public class OpenAiCompatibleClient {

    private final RestTemplateBuilder builder;
    private final ObjectMapper mapper = new ObjectMapper();

    public OpenAiCompatibleClient(RestTemplateBuilder builder) {
        this.builder = builder;
    }

    public String chat(String baseUrl, String apiKey, String model,
                       String systemPrompt, String userPrompt, int maxTokens, int timeoutSeconds) {
        RestTemplate rest = builder
                .setConnectTimeout(Duration.ofSeconds(Math.max(timeoutSeconds, 5)))
                .setReadTimeout(Duration.ofSeconds(Math.max(timeoutSeconds, 5)))
                .build();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);

        List<Map<String, String>> messages = new ArrayList<>();
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            Map<String, String> sys = new LinkedHashMap<>();
            sys.put("role", "system");
            sys.put("content", systemPrompt);
            messages.add(sys);
        }
        Map<String, String> usr = new LinkedHashMap<>();
        usr.put("role", "user");
        usr.put("content", userPrompt);
        messages.add(usr);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", messages);
        body.put("max_tokens", maxTokens > 0 ? maxTokens : 1024);
        body.put("stream", false);

        String url = baseUrl.endsWith("/") ? baseUrl + "chat/completions" : baseUrl + "/chat/completions";
        ResponseEntity<String> resp = rest.postForEntity(url, new HttpEntity<>(body, headers), String.class);
        if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
            throw new IllegalStateException("模型接口返回异常状态：" + resp.getStatusCode());
        }
        JsonNode root;
        try {
            root = mapper.readTree(resp.getBody());
        } catch (Exception e) {
            throw new IllegalStateException("模型接口返回内容无法解析：" + e.getMessage());
        }
        JsonNode choices = root.path("choices");
        if (!choices.isArray() || choices.isEmpty()) {
            throw new IllegalStateException("模型接口未返回 choices：" + resp.getBody().substring(0, Math.min(200, resp.getBody().length())));
        }
        String content = choices.get(0).path("message").path("content").asText("");
        if (content.isBlank()) throw new IllegalStateException("模型返回内容为空");
        return content;
    }
}
