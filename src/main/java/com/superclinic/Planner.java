package com.superclinic;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class Planner {
    private final LlmClient llm;
    private final PromptBuilder prompts;
    private final ObjectMapper om = new ObjectMapper();

    public Planner(LlmClient llm, PromptBuilder prompts) {
        this.llm = llm; this.prompts = prompts;
    }

    public PlanResult plan(String history, String userMessage) {
        try {
            String prompt = prompts.buildPlannerPrompt(history, userMessage);
            String raw = llm.complete(prompt, 400);
            JsonNode n = om.readTree(raw);
            return PlanResult.fromJson(n);
        } catch (Exception e) {
            return PlanResult.clarify("I couldn't understand your request. Please specify doctor/department and time.");
        }
    }
}
