package com.superclinic;

import com.superclinic.dao.ClinicRepository;
import com.superclinic.dao.Slot;
import com.superclinic.model.Doctor;
import com.superclinic.util.DateUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

public class IntentRouter {
    private final ClinicRepository repo;
    private final PromptBuilder prompts;
    private final LlmClient llm;

    public IntentRouter(ClinicRepository repo, PromptBuilder prompts, LlmClient llm) {
        this.repo = repo; this.prompts = prompts; this.llm = llm;
    }

    public String execute(PlanResult p) {
        return switch (p.intent()) {
            case "CHECK_AVAILABILITY" -> handleCheck(p);
            case "BOOK_APPOINTMENT"   -> handleBook(p);
            case "CANCEL_APPOINTMENT" -> handleCancel(p);
            case "APPOINTMENT_INFO"   -> handleInfo(p);
            case "SMALL_TALK"         -> "ACTION: SMALL_TALK\nRESULT: (no tool action)";
            default                   -> "ACTION: UNKNOWN\nRESULT: Unsupported intent.";
        };
    }

    private String handleCheck(PlanResult p) {
        Doctor doc = repo.resolveDoctor(p.doctorName(), p.department());
        if (doc == null) {
            return "ACTION: CHECK_AVAILABILITY\nINPUT: " + p + "\nRESULT: NO_DOCTOR";
        }
        LocalDate date = DateUtil.resolveDate(p.targetDate());
        List<Slot> free = repo.freeSlots(doc.id(), date);
        String list = free.stream().map(Slot::toString).collect(Collectors.joining(", "));
        return "ACTION: CHECK_AVAILABILITY\nINPUT: " + p + "\nRESULT: " + (list.isBlank()?"NO_SLOTS":("Available slots: " + list));
    }

    private String handleBook(PlanResult p) {
        Doctor doc = repo.resolveDoctor(p.doctorName(), p.department());
        if (doc == null) {
            return "ACTION: BOOK_APPOINTMENT\nINPUT: " + p + "\nRESULT: FAILED_NO_DOCTOR";
        }
        LocalDate date = DateUtil.resolveDate(p.targetDate());
        String time = p.targetTime()!=null ? p.targetTime() : "10:00";
        LocalDateTime start = DateUtil.combine(date, time);
        boolean ok = repo.book(doc.id(), p.patientName()==null?"Guest":p.patientName(), start);
        return ok
            ? "ACTION: BOOK_APPOINTMENT\nINPUT: " + p + "\nRESULT: CONFIRMED at " + start
            : "ACTION: BOOK_APPOINTMENT\nINPUT: " + p + "\nRESULT: FAILED_SLOT_TAKEN";
    }

    private String handleCancel(PlanResult p) {
        // Simplified demo: cancel latest appt for patient/doctor/date if any
        Doctor doc = repo.resolveDoctor(p.doctorName(), p.department());
        LocalDate date = DateUtil.resolveDate(p.targetDate());
        boolean ok = repo.cancelLatest(doc==null?null:doc.id(), p.patientName(), date);
        return ok
            ? "ACTION: CANCEL_APPOINTMENT\nINPUT: " + p + "\nRESULT: CANCELLED"
            : "ACTION: CANCEL_APPOINTMENT\nINPUT: " + p + "\nRESULT: NOT_FOUND";
    }

    private String handleInfo(PlanResult p) {
        Doctor doc = repo.resolveDoctor(p.doctorName(), p.department());
        LocalDate date = DateUtil.resolveDate(p.targetDate());
        String info = repo.info(doc==null?null:doc.id(), p.patientName(), date);
        return "ACTION: APPOINTMENT_INFO\nINPUT: " + p + "\nRESULT: " + (info==null?"NONE":info);
    }
}
