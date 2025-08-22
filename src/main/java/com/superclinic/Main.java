package com.superclinic;

import com.superclinic.dao.ClinicRepository;
import com.superclinic.util.DateUtil;
import com.superclinic.LlmClient;
import com.superclinic.PromptBuilder;
import com.superclinic.Planner;
import com.superclinic.PlanResult;
import com.superclinic.IntentRouter;

import java.io.BufferedReader;
import java.io.InputStreamReader;

public class Main {
    public static void main(String[] args) throws Exception {
        // Config from environment
        String apiKey = getenvOrDie("OPENAI_API_KEY");
        String model  = getenvDefault("LLM_MODEL", "gpt-3.5-turbo-instruct");
        String url    = getenvDefault("LLM_COMPLETIONS_URL", "https://api.openai.com/v1/completions");

        System.out.println("Welcome to the Super Clinic!");
        System.out.println("(Type 'exit' to quit)\n");

        // Init components
        LlmClient llm = new LlmClient(apiKey, model, url);
        PromptBuilder prompts = new PromptBuilder();
        ClinicRepository repo = new ClinicRepository(); // H2 in-memory with seed data
        IntentRouter router = new IntentRouter(repo, prompts, llm);
        Planner planner = new Planner(llm, prompts);

        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
        String history = "";
        while (true) {
            System.out.print("You: ");
            String user = br.readLine();
            if (user == null || user.equalsIgnoreCase("exit")) break;

            // 1) Plan
            PlanResult plan = planner.plan(history, user);
            if ("CLARIFY".equals(plan.intent())) {
                System.out.println("Agent: I need a bit more info: " + plan.notes());
                history += "\nUser: " + user + "\nAssistant: I need a bit more info: " + plan.notes();
                continue;
            }

            // 2) Execute
            String toolResult = router.execute(plan);

            // 3) Final answer
            String reply = llm.complete(prompts.buildAnswererPrompt(toolResult, user), 300);
            System.out.println("Agent: " + reply);

            history += "\nUser: " + user + "\nAssistant: " + reply;
        }

        System.out.println("Agent: Thank you for contacting Super Clinic. Have a good day!");
    }

    private static String getenvOrDie(String k) {
        String v = System.getenv(k);
        if (v == null || v.isBlank()) {
            throw new IllegalStateException("Missing env var: " + k);
        }
        return v;
    }
    private static String getenvDefault(String k, String def) {
        String v = System.getenv(k);
        return (v == null || v.isBlank()) ? def : v;
    }
}
