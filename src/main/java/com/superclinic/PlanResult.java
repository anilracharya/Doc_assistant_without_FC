package com.superclinic;

import com.fasterxml.jackson.databind.JsonNode;

public record PlanResult(
    String intent, String doctorName, String department,
    String targetDate, String targetTime, String patientName,
    String notes, double confidence
) {
    public static PlanResult fromJson(JsonNode n) {
        return new PlanResult(
            n.path("intent").asText("CLARIFY"),
            v(n, "doctor_name"),
            v(n, "department"),
            v(n, "target_date"),
            v(n, "target_time"),
            v(n, "patient_name"),
            v(n, "notes"),
            n.path("confidence").asDouble(0.0)
        );
    }
    public static PlanResult clarify(String why) {
        return new PlanResult("CLARIFY", null, null, null, null, null, why, 0.0);
    }
    private static String v(JsonNode n, String k){
        String s = n.path(k).isMissingNode() ? null : n.path(k).isNull()? null : n.path(k).asText();
        if (s == null) return null;
        return s.isBlank()? null : s;
    }
}
