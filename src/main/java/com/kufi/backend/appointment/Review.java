package com.kufi.backend.appointment;
import com.kufi.backend.shop.BarberShop;
import com.kufi.backend.user.UserAccount;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity @Table(name="reviews",uniqueConstraints=@UniqueConstraint(name="uk_review_appointment",columnNames="appointment_id"))
public class Review {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="appointment_id",nullable=false)
    public Appointment appointment;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="shop_id",nullable=false)
    public BarberShop shop;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="customer_id",nullable=false)
    public UserAccount customer;
    @Column(nullable=false) public int stars;
    @Column(nullable=false,length=1000) public String comment;
    @Column(nullable=false) public LocalDateTime createdAt;
    protected Review() {}
    public Review(Appointment appointment,int stars,String comment) {
        this.appointment=appointment;this.shop=appointment.shop;this.customer=appointment.customer;
        this.stars=stars;this.comment=comment;this.createdAt=LocalDateTime.now();
    }
}
