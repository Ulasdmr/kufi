package com.kufi.backend.shop;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface StaffMemberRepository extends JpaRepository<StaffMember,Long> {
    Optional<StaffMember> findByShopIdAndDefaultStaffTrue(Long shopId);
    Optional<StaffMember> findByIdAndShopId(Long id,Long shopId);
    List<StaffMember> findByShopIdOrderByIdAsc(Long shopId);
}
