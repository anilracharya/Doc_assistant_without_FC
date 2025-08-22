package com.superclinic.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class DateUtil {
    public static LocalDate resolveDate(String iso) {
        if (iso == null || iso.isBlank()) return LocalDate.now();
        return LocalDate.parse(iso);
    }
    public static LocalDateTime combine(LocalDate date, String hhmm) {
        LocalTime t = LocalTime.parse(hhmm.length()==5? hhmm : (hhmm+":00"));
        return LocalDateTime.of(date, t);
    }
}
