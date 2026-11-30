package com.kufi.backend.appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
public interface AppointmentRepository extends JpaRepository<Appointment,Long> {
    // Retained for Week 6's existing shop-level concurrency test.
    @Query("select case when count(a)>0 then true else false end from Appointment a where a.shop.id=:shopId and a.status<>:cancelled and a.startTime<:endTime and a.endTime>:startTime")
    boolean existsOverlappingAppointment(@Param("shopId") Long shopId,@Param("startTime") LocalDateTime start,
            @Param("endTime") LocalDateTime end,@Param("cancelled") AppointmentStatus cancelled);

    @Query("select case when count(a)>0 then true else false end from Appointment a " +
            "where a.shop.id=:shopId and (a.staff.id=:staffId or (:defaultStaff=true and a.staff is null)) " +
            "and a.status<>:cancelled and a.startTime<:endTime and a.endTime>:startTime")
    boolean existsOverlappingForStaff(@Param("shopId") Long shopId,@Param("staffId") Long staffId,
            @Param("defaultStaff") boolean defaultStaff,@Param("startTime") LocalDateTime start,
            @Param("endTime") LocalDateTime end,@Param("cancelled") AppointmentStatus cancelled);

    @Query("select case when count(a)>0 then true else false end from Appointment a " +
            "where a.shop.id=:shopId and (a.staff.id=:staffId or (:defaultStaff=true and a.staff is null)) " +
            "and a.status<>:cancelled and a.id<>:excludeId " +
            "and a.startTime<:endTime and a.endTime>:startTime")
    boolean existsOverlappingForStaffExcept(@Param("shopId") Long shopId,@Param("staffId") Long staffId,
            @Param("defaultStaff") boolean defaultStaff,@Param("startTime") LocalDateTime start,
            @Param("endTime") LocalDateTime end,@Param("cancelled") AppointmentStatus cancelled,
            @Param("excludeId") Long excludeId);

    @Query("select a from Appointment a where a.shop.id=:shopId " +
            "and (a.staff.id=:staffId or (:defaultStaff=true and a.staff is null)) " +
            "and a.status<>:cancelled and a.startTime<:rangeEnd and a.endTime>:rangeStart")
    List<Appointment> activeForStaffBetween(@Param("shopId") Long shopId,@Param("staffId") Long staffId,
            @Param("defaultStaff") boolean defaultStaff,@Param("rangeStart") LocalDateTime rangeStart,
            @Param("rangeEnd") LocalDateTime rangeEnd,@Param("cancelled") AppointmentStatus cancelled);

    List<Appointment> findByShopIdAndStaffIsNull(Long shopId);

    @Query("select a from Appointment a where a.customer.email=:email or a.shop.owner.email=:email order by a.startTime desc")
    List<Appointment> findVisibleTo(@Param("email") String email);
}
