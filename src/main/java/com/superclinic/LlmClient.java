package com.superclinic;

import okhttp3.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class LlmClient {
    private final OkHttpClient http = new OkHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();
    private final String apiKey;
    private final String model;
    private final String baseUrl;

    public LlmClient(String apiKey, String model, String baseUrl) {
        this.apiKey = apiKey;
        this.model = model;
        this.baseUrl = baseUrl;
    }

    public String complete(String prompt, int maxTokens) throws Exception {
        String json = mapper.createObjectNode()
            .put("model", model)
            .put("prompt", prompt)
            .put("temperature", 0.2)
            .put("max_tokens", maxTokens)
            .toString();

        Request req = new Request.Builder()
            .url(baseUrl)
            .addHeader("Authorization", "Bearer " + apiKey)
            .addHeader("Content-Type", "application/json")
            .post(RequestBody.create(json, MediaType.parse("application/json")))
            .build();

        try (Response resp = http.newCall(req).execute()) {
            if (!resp.isSuccessful()) {
                throw new RuntimeException("LLM HTTP " + resp.code() + " - " + (resp.body()==null?"":resp.body().string()));
            }
            JsonNode root = mapper.readTree(resp.body().string());
            // Adjust selector for your provider (choices[0].text for OpenAI completions)
            String out = root.at("/choices/0/text").asText().trim();
            return out;
        }
    }
}
