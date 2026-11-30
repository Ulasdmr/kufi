package com.kufi.backend.appointment;

import com.kufi.backend.shop.*;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Local MVP compatibility: existing Week 7 shops/bookings lacked a staff association. */
@Component
public class DefaultStaffMigration implements ApplicationRunner {
    private final BarberShopRepository shops;
    private final StaffMemberRepository staff;
    private final AppointmentRepository appointments;
    public DefaultStaffMigration(BarberShopRepository shops,StaffMemberRepository staff,AppointmentRepository appointments) {
        this.shops=shops;this.staff=staff;this.appointments=appointments;
    }
    @Override @Transactional
    public void run(ApplicationArguments ignored) {
        for (BarberShop shop: shops.findAll()) {
            StaffMember defaultMember=staff.findByShopIdAndDefaultStaffTrue(shop.id)
                    .orElseGet(()->staff.save(new StaffMember(shop,"Default staff",true)));
            for (Appointment appointment: appointments.findByShopIdAndStaffIsNull(shop.id)) {
                appointment.staff=defaultMember;
            }
        }
    }
}
