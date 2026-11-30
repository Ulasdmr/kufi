package com.kufi.backend.shop;

import jakarta.persistence.*;

@Entity
@Table(name="staff_members", indexes=@Index(name="idx_staff_shop", columnList="shop_id"))
public class StaffMember {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="shop_id",nullable=false)
    public BarberShop shop;
    @Column(nullable=false,length=120) public String name;
    @Column(nullable=false) public boolean active=true;
    @Column(nullable=false) public boolean defaultStaff=false;

    protected StaffMember() {}
    public StaffMember(BarberShop shop,String name,boolean defaultStaff) {
        this.shop=shop;this.name=name;this.defaultStaff=defaultStaff;
    }
    public Long getId(){return id;}
    public BarberShop getShop(){return shop;}
    public String getName(){return name;}
    public boolean isActive(){return active;}
    public boolean isDefaultStaff(){return defaultStaff;}
}
