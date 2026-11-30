package com.kufi.backend.appointment;
import com.kufi.backend.common.ApiException;
import com.kufi.backend.shop.BarberShopRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.List;

@RestController
public class ReviewController {
    private final ReviewRepository reviews;
    private final AppointmentRepository appointments;
    private final BarberShopRepository shops;
    public ReviewController(ReviewRepository reviews,AppointmentRepository appointments,BarberShopRepository shops) {
        this.reviews=reviews;this.appointments=appointments;this.shops=shops;
    }
    public record ReviewRequest(@NotNull @Min(1) @Max(5) Integer stars,@NotBlank @Size(max=1000) String comment) { }
    public record ReviewView(Long reviewId,Long shopId,int stars,String comment,LocalDateTime createdAt) { }
    @PostMapping("/api/v1/appointments/{id}/review") @Transactional
    public ResponseEntity<ReviewView> create(@PathVariable Long id,@Valid @RequestBody ReviewRequest req,Authentication auth) {
        Appointment a=appointments.findById(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Appointment not found"));
        if(!a.customer.getEmail().equalsIgnoreCase(auth.getName()))
            throw new ApiException(HttpStatus.FORBIDDEN,"Only the appointment customer can review");
        if(a.status!=AppointmentStatus.CONFIRMED||!a.endTime.isBefore(LocalDateTime.now()))
            throw new ApiException(HttpStatus.CONFLICT,"Reviews require a completed, non-cancelled appointment");
        if(reviews.existsByAppointmentId(id)) throw new ApiException(HttpStatus.CONFLICT,"Appointment already reviewed");
        Review review=reviews.saveAndFlush(new Review(a,req.stars(),req.comment().trim()));
        return ResponseEntity.status(HttpStatus.CREATED).body(toView(review));
    }
    @GetMapping("/api/v1/shops/{shopId}/reviews") @Transactional(readOnly=true)
    public List<ReviewView> list(@PathVariable Long shopId) {
        if(!shops.existsById(shopId)) throw new ApiException(HttpStatus.NOT_FOUND,"Shop not found");
        return reviews.findByShopIdOrderByCreatedAtDesc(shopId).stream().map(ReviewController::toView).toList();
    }
    private static ReviewView toView(Review r) {
        return new ReviewView(r.id,r.shop.getId(),r.stars,r.comment,r.createdAt);
    }
}
