package com.superclinic.dao;

import java.time.LocalDateTime;

public class Slot {
    public final LocalDateTime start;
    public final LocalDateTime end;
    public Slot(LocalDateTime s, LocalDateTime e){ this.start=s; this.end=e; }
    public String toString(){ return start.toLocalTime() + "-" + end.toLocalTime(); }
}
