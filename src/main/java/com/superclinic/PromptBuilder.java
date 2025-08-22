package com.superclinic;

public class PromptBuilder {
    private static final String PLANNER_PREAMBLE = String.join("\n",
        "You extract intent & slots for a clinic assistant.",
        "Return ONLY one JSON object on a single line. No commentary.",
        "Fields: intent, doctor_name, department, target_date(YYYY-MM-DD), target_time(HH:mm or null), patient_name, notes, confidence.",
        "Assume timezone: Asia/Kolkata.",
        "Map 'tomorrow','Friday','morning'(10:00),'afternoon'(14:00),'evening'(18:00) to concrete ISO forms.",
        "If unsure, use intent:'CLARIFY' and say what's missing in notes."
    );

    private static final String FEWSHOTS = String.join("\n",
        "Example 1:",
        "User: Can I meet Dr Rao on Friday morning?",
        "{\"intent\":\"CHECK_AVAILABILITY\",\"doctor_name\":\"Dr Rao\",\"department\":null,\"target_date\":\"<next Friday>\",\"target_time\":\"10:00\",\"patient_name\":null,\"notes\":null,\"confidence\":0.84}",
        "",
        "Example 2:",
        "User: Book me with a cardiologist tomorrow at 11",
        "{\"intent\":\"BOOK_APPOINTMENT\",\"doctor_name\":null,\"department\":\"Cardiology\",\"target_date\":\"<tomorrow>\",\"target_time\":\"11:00\",\"patient_name\":null,\"notes\":null,\"confidence\":0.88}",
        "",
        "Example 3:",
        "User: I have itchy rashes. What doctor should I see?",
        "{\"intent\":\"CLARIFY\",\"doctor_name\":null,\"department\":\"Dermatology\",\"target_date\":null,\"target_time\":null,\"patient_name\":null,\"notes\":\"Suggest Dermatology; ask if they want to book and when\",\"confidence\":0.65}"
    );

    public String buildPlannerPrompt(String history, String userMsg) {
        return PLANNER_PREAMBLE + "\n" + FEWSHOTS + "\n" +
               "Chat history:\n" + history + "\n" +
               "User: " + userMsg + "\n" +
               "JSON:";
    }

    public String buildAnswererPrompt(String toolResult, String userMsg) {
        return String.join("\n",
            "You are a helpful clinic assistant.",
            "Given the tool result, write a clear, friendly reply in 1-3 sentences.",
            "If offering times, present 1-3 slot options and ask for confirmation succinctly.",
            "Tool result:\n" + toolResult,
            "User: " + userMsg,
            "Assistant:"
        );
    }
}
