package com.kufi.backend.appointment;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController @RequestMapping("/api/v1/shops")
public class AvailabilityController {
    private final AppointmentService bookings;
    public AvailabilityController(AppointmentService bookings) {this.bookings=bookings;}
    @GetMapping("/{shopId}/slots")
    public List<AppointmentService.SlotView> slots(@PathVariable Long shopId,
          @RequestParam Long serviceId,@RequestParam(required=false) Long staffId,
          @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date) {
        return bookings.slots(shopId,serviceId,staffId,date);
    }
}
