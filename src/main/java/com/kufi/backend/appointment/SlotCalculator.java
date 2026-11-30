package com.kufi.backend.appointment;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Deterministic slot generation independent of Spring and the database. */
public final class SlotCalculator {
    private SlotCalculator() { }
    public record Interval(LocalDateTime start,LocalDateTime end) { }

    /** Start times on a 15-minute grid, with half-open [start,end) booking semantics. */
    public static List<LocalDateTime> availableStarts(LocalDate date,LocalTime opening,LocalTime closing,
            int durationMinutes,LocalDateTime now,List<Interval> reserved) {
        if(date==null||opening==null||closing==null||now==null||reserved==null||
                durationMinutes<=0||durationMinutes>480||!opening.isBefore(closing))
            throw new IllegalArgumentException("Invalid availability parameters");
        List<LocalDateTime> result=new ArrayList<>();
        for(LocalDateTime start=date.atTime(opening);
            !start.plusMinutes(durationMinutes).toLocalDate().isAfter(date) &&
                !start.plusMinutes(durationMinutes).toLocalTime().isAfter(closing);
            start=start.plusMinutes(15)) {
            if(!start.isAfter(now)) continue;
            LocalDateTime end=start.plusMinutes(durationMinutes);
            boolean occupied=false;
            for(Interval interval: reserved) {
                if(BookingTimeRules.overlaps(interval.start,interval.end,start,end)) {
                    occupied=true;break;
                }
            }
            if(!occupied) result.add(start);
        }
        return result;
    }
}
