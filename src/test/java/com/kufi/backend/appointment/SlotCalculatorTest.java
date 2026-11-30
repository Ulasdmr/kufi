package com.kufi.backend.appointment;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class SlotCalculatorTest {
    LocalDate day=LocalDate.of(2030,5,10);
    LocalDateTime now=day.minusDays(1).atStartOfDay();
    LocalTime open=LocalTime.of(9,0), close=LocalTime.of(11,0);

    @Test void W8_S01_emptyScheduleContainsQuarterHourStarts() {
        var starts=SlotCalculator.availableStarts(day,open,close,45,now,List.of());
        assertEquals(6,starts.size());
        assertEquals(day.atTime(9,0),starts.get(0));
        assertEquals(day.atTime(10,15),starts.get(5));
    }
    @Test void W8_S02_conflictRemovesOverlappingButNotAdjacentIntervals() {
        var reserved=List.of(new SlotCalculator.Interval(day.atTime(9,45),day.atTime(10,30)));
        var starts=SlotCalculator.availableStarts(day,open,close,45,now,reserved);
        assertFalse(starts.contains(day.atTime(9,15)));
        assertFalse(starts.contains(day.atTime(10,15)));
        assertEquals(List.of(day.atTime(9,0)),starts);
    }
    @Test void W8_S03_todayFiltersPastTimes() {
        var starts=SlotCalculator.availableStarts(day,open,close,45,day.atTime(9,30),List.of());
        assertEquals(day.atTime(9,45),starts.get(0));
    }
    @Test void W8_S04_invalidHoursRejected() {
        assertThrows(IllegalArgumentException.class,
                ()->SlotCalculator.availableStarts(day,close,open,45,now,List.of()));
    }
}
