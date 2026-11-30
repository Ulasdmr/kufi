package com.kufi.backend.appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ReviewRepository extends JpaRepository<Review,Long> {
    boolean existsByAppointmentId(Long appointmentId);
    List<Review> findByShopIdOrderByCreatedAtDesc(Long shopId);
}
