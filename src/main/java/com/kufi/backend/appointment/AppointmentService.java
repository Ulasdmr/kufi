package com.kufi.backend.appointment;
import com.kufi.backend.common.ApiException;
import com.kufi.backend.shop.*;
import com.kufi.backend.user.Role;
import com.kufi.backend.user.UserAccount;
import com.kufi.backend.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;

@Service
public class AppointmentService {
    private final AppointmentRepository appointments;
    private final BarberShopRepository shops;
    private final ServiceOfferingRepository services;
    private final StaffMemberRepository staff;
    private final UserRepository users;
    @PersistenceContext private EntityManager entityManager;
    public AppointmentService(AppointmentRepository appointments,BarberShopRepository shops,
            ServiceOfferingRepository services,StaffMemberRepository staff,UserRepository users) {
        this.appointments=appointments;this.shops=shops;this.services=services;this.staff=staff;this.users=users;
    }
    public record AppointmentView(Long appointmentId,Long shopId,String shopName,Long serviceId,String serviceName,
                                  LocalDateTime startTime,LocalDateTime endTime,String status,Long staffId,String staffName) { }
    public record SlotView(LocalDateTime startTime,LocalDateTime endTime) { }

    // Preserves all pre-Week-8 Java clients and Week 6 JUnit tests.
    @Transactional
    public AppointmentView book(Long shopId,Long serviceId,LocalDateTime start,String email) {
        return book(shopId,serviceId,null,start,email);
    }
    @Transactional
    public AppointmentView book(Long shopId,Long serviceId,Long staffId,LocalDateTime start,String email) {
        UserAccount customer=users.findByEmailIgnoreCase(email)
                .orElseThrow(()->new ApiException(HttpStatus.UNAUTHORIZED,"Account not found"));
        if(customer.role!=Role.CUSTOMER) throw new ApiException(HttpStatus.FORBIDDEN,"Only customers can book");
        // Shop-row lock is conservative: safe across staff, at the cost of serializing same-shop writes.
        BarberShop shop=lockedShop(shopId);
        ServiceOffering service=shopService(shopId,serviceId);
        StaffMember member=resolveStaffForBooking(shop,staffId);
        LocalDateTime end=validateTime(shop,service,start);
        if(appointments.existsOverlappingForStaff(shopId,member.getId(),member.isDefaultStaff(),start,end,AppointmentStatus.CANCELLED))
            throw new ApiException(HttpStatus.CONFLICT,"Time slot conflict: selected staff member is booked");
        Appointment a=appointments.saveAndFlush(new Appointment(customer,shop,service,member,start,end));
        return map(a);
    }
    @Transactional
    public AppointmentView reschedule(Long appointmentId,LocalDateTime start,Long staffId,String email) {
        Appointment original=appointments.findById(appointmentId)
                .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Appointment not found"));
        // Lock shop first, then reload the appointment inside the transaction.
        BarberShop shop=lockedShop(original.shop.getId());
        Appointment a=appointments.findById(appointmentId)
                .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Appointment not found"));
        entityManager.refresh(a);
        authorize(a,email);
        if(a.status!=AppointmentStatus.CONFIRMED)
            throw new ApiException(HttpStatus.CONFLICT,"Cancelled appointment cannot be rescheduled");
        StaffMember member=resolveStaffForBooking(shop,staffId==null?(a.staff==null?null:a.staff.getId()):staffId);
        LocalDateTime end=validateTime(shop,a.service,start);
        if(appointments.existsOverlappingForStaffExcept(shop.getId(),member.getId(),member.isDefaultStaff(),start,end,AppointmentStatus.CANCELLED,a.id))
            throw new ApiException(HttpStatus.CONFLICT,"Time slot conflict: selected staff member is booked");
        a.staff=member;a.startTime=start;a.endTime=end;
        return map(a);
    }
    @Transactional
    public AppointmentView cancel(Long appointmentId,String email) {
        Appointment initial=appointments.findById(appointmentId)
                .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Appointment not found"));
        lockedShop(initial.shop.getId());
        Appointment a=appointments.findById(appointmentId)
                .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Appointment not found"));
        entityManager.refresh(a);
        authorize(a,email);
        a.status=AppointmentStatus.CANCELLED;
        return map(a);
    }
    @Transactional(readOnly=true)
    public List<SlotView> slots(Long shopId,Long serviceId,Long staffId,LocalDate date) {
        if(date==null||date.isBefore(LocalDate.now())||date.isAfter(LocalDate.now().plusMonths(3)))
            throw new ApiException(HttpStatus.BAD_REQUEST,"Date must be within the next 3 months");
        BarberShop shop=shops.findById(shopId)
                .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Shop not found"));
        ServiceOffering service=shopService(shopId,serviceId);
        StaffMember member=staffId==null
                ?staff.findByShopIdAndDefaultStaffTrue(shopId).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Default staff missing"))
                :staff.findByIdAndShopId(staffId,shopId).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Staff member not found"));
        if(!member.isActive()) throw new ApiException(HttpStatus.CONFLICT,"Staff member is inactive");
        List<Appointment> reserved=appointments.activeForStaffBetween(shopId,member.getId(),member.isDefaultStaff(),
                date.atStartOfDay(),date.plusDays(1).atStartOfDay(),AppointmentStatus.CANCELLED);
        List<SlotCalculator.Interval> intervals=reserved.stream()
                .map(a->new SlotCalculator.Interval(a.startTime,a.endTime)).toList();
        return SlotCalculator.availableStarts(date,shop.getOpeningTime(),shop.getClosingTime(),
                service.getDurationMinutes(),LocalDateTime.now(),intervals).stream()
                .map(start->new SlotView(start,start.plusMinutes(service.getDurationMinutes()))).toList();
    }
    @Transactional(readOnly=true)
    public List<AppointmentView> my(String email) {
        return appointments.findVisibleTo(email).stream().map(AppointmentService::map).toList();
    }
    private BarberShop lockedShop(Long id) {
        return shops.findByIdForUpdate(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Shop not found"));
    }
    private ServiceOffering shopService(Long shopId,Long serviceId) {
        ServiceOffering service=services.findById(serviceId).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Service not found"));
        if(!service.getShop().getId().equals(shopId))
            throw new ApiException(HttpStatus.BAD_REQUEST,"Service does not belong to selected shop");
        return service;
    }
    private StaffMember resolveStaffForBooking(BarberShop shop,Long staffId) {
        StaffMember member=staffId==null
                ?staff.findByShopIdAndDefaultStaffTrue(shop.getId()).orElseGet(()->staff.save(new StaffMember(shop,"Default staff",true)))
                :staff.findByIdAndShopId(staffId,shop.getId()).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Staff member not found"));
        if(!member.isActive()) throw new ApiException(HttpStatus.CONFLICT,"Staff member is inactive");
        return member;
    }
    private LocalDateTime validateTime(BarberShop shop,ServiceOffering service,LocalDateTime start) {
        if(start==null||!start.isAfter(LocalDateTime.now()))
            throw new ApiException(HttpStatus.BAD_REQUEST,"Appointment must be in the future");
        LocalDateTime end=BookingTimeRules.calculateEnd(start,service.getDurationMinutes());
        if(!BookingTimeRules.withinShopHours(start,end,shop.getOpeningTime(),shop.getClosingTime()))
            throw new ApiException(HttpStatus.BAD_REQUEST,"Appointment is outside shop operating hours");
        return end;
    }
    private void authorize(Appointment a,String email) {
        boolean customer=a.customer.getEmail().equalsIgnoreCase(email);
        boolean owner=a.shop.getOwner().getEmail().equalsIgnoreCase(email);
        if(!customer&&!owner) throw new ApiException(HttpStatus.FORBIDDEN,"Cannot modify another user's appointment");
    }
    private static AppointmentView map(Appointment a) {
        return new AppointmentView(a.id,a.shop.getId(),a.shop.getName(),a.service.getId(),a.service.getName(),
                a.startTime,a.endTime,a.status.name(),a.staff==null?null:a.staff.getId(),a.staff==null?null:a.staff.getName());
    }
}
