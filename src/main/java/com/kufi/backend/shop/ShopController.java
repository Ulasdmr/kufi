package com.kufi.backend.shop;
import com.kufi.backend.common.ApiException;
import com.kufi.backend.user.UserAccount;
import com.kufi.backend.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

@RestController @RequestMapping("/api/v1/shops")
public class ShopController {
    private final BarberShopRepository shops;
    private final ServiceOfferingRepository services;
    private final StaffMemberRepository staff;
    private final UserRepository users;
    public ShopController(BarberShopRepository shops,ServiceOfferingRepository services,StaffMemberRepository staff,UserRepository users) {
        this.shops=shops;this.services=services;this.staff=staff;this.users=users;
    }
    public record ShopRequest(@NotBlank String name,@NotBlank String city,@NotBlank String district,
                              @NotBlank String address,@NotNull LocalTime openingTime,@NotNull LocalTime closingTime) { }
    public record ShopResponse(Long shopId,String name,String city,String district,String address,
                               LocalTime openingTime,LocalTime closingTime) { }
    public record ServiceRequest(@NotBlank String name,@NotNull @Min(1) @Max(480) Integer durationMinutes,
                                 @NotNull @DecimalMin(value="0.0",inclusive=false) BigDecimal price) { }
    public record ServiceResponse(Long serviceId,Long shopId,String name,int durationMinutes,BigDecimal price) { }
    public record StaffRequest(@NotBlank @Size(max=120) String name) { }
    public record StaffUpdateRequest(@NotBlank @Size(max=120) String name,@NotNull Boolean active) { }
    public record StaffResponse(Long staffId,Long shopId,String name,boolean active,boolean defaultStaff) { }

    // The owner dashboard must never guess ownership from the public salon list.
    @GetMapping("/mine") @Transactional(readOnly=true)
    public List<ShopResponse> mine(Authentication auth) {
        return shops.findOwnedByEmail(auth.getName()).stream().map(ShopController::toShop).toList();
    }
    @PostMapping @Transactional
    public ResponseEntity<ShopResponse> create(@Valid @RequestBody ShopRequest req, Authentication auth) {
        if(!req.openingTime().isBefore(req.closingTime()))
            throw new ApiException(HttpStatus.BAD_REQUEST,"Closing time must be after opening time");
        UserAccount owner=currentUser(auth);
        BarberShop s=shops.save(new BarberShop(owner,req.name().trim(),req.city().trim(),req.district().trim(),
                req.address().trim(),req.openingTime(),req.closingTime()));
        // Backward compatible default resource for old booking requests without staffId.
        staff.save(new StaffMember(s,"Default staff",true));
        return ResponseEntity.status(HttpStatus.CREATED).body(toShop(s));
    }
    @GetMapping @Transactional(readOnly=true)
    public List<ShopResponse> list(@RequestParam(required=false) String district,@RequestParam(required=false) String name) {
        String d=(district==null||district.isBlank())?null:district.trim();
        String n=(name==null||name.isBlank())?null:name.trim();
        List<BarberShop> found;
        if(d!=null&&n!=null) found=shops.findByDistrictIgnoreCaseAndNameContainingIgnoreCase(d,n);
        else if(d!=null) found=shops.findByDistrictIgnoreCase(d);
        else if(n!=null) found=shops.findByNameContainingIgnoreCase(n);
        else found=shops.findAll();
        return found.stream().map(ShopController::toShop).toList();
    }
    @PostMapping("/{shopId}/services") @Transactional
    public ResponseEntity<ServiceResponse> addService(@PathVariable Long shopId,@Valid @RequestBody ServiceRequest req,Authentication auth) {
        BarberShop shop=ownedShop(shopId,auth);
        ServiceOffering s=services.save(new ServiceOffering(shop,req.name().trim(),req.durationMinutes(),req.price()));
        return ResponseEntity.status(HttpStatus.CREATED).body(toService(s));
    }
    @GetMapping("/{shopId}/services") @Transactional(readOnly=true)
    public List<ServiceResponse> listServices(@PathVariable Long shopId) {
        if(!shops.existsById(shopId)) throw new ApiException(HttpStatus.NOT_FOUND,"Shop not found");
        return services.findByShopId(shopId).stream().map(ShopController::toService).toList();
    }
    @GetMapping("/{shopId}/staff") @Transactional(readOnly=true)
    public List<StaffResponse> listStaff(@PathVariable Long shopId) {
        if(!shops.existsById(shopId)) throw new ApiException(HttpStatus.NOT_FOUND,"Shop not found");
        return staff.findByShopIdOrderByIdAsc(shopId).stream().map(ShopController::toStaff).toList();
    }
    @PostMapping("/{shopId}/staff") @Transactional
    public ResponseEntity<StaffResponse> addStaff(@PathVariable Long shopId,@Valid @RequestBody StaffRequest req,Authentication auth) {
        BarberShop shop=ownedShop(shopId,auth);
        StaffMember member=staff.save(new StaffMember(shop,req.name().trim(),false));
        return ResponseEntity.status(HttpStatus.CREATED).body(toStaff(member));
    }
    @PatchMapping("/{shopId}/staff/{staffId}") @Transactional
    public StaffResponse updateStaff(@PathVariable Long shopId,@PathVariable Long staffId,
                                     @Valid @RequestBody StaffUpdateRequest req,Authentication auth) {
        ownedShop(shopId,auth);
        StaffMember member=staff.findByIdAndShopId(staffId,shopId)
                .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Staff member not found"));
        member.name=req.name().trim();
        member.active=req.active();
        return toStaff(member);
    }
    private BarberShop ownedShop(Long shopId,Authentication auth) {
        BarberShop shop=shops.findById(shopId).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Shop not found"));
        if(!shop.getOwner().getEmail().equalsIgnoreCase(auth.getName()))
            throw new ApiException(HttpStatus.FORBIDDEN,"You do not own this shop");
        return shop;
    }
    private UserAccount currentUser(Authentication auth) {
        return users.findByEmailIgnoreCase(auth.getName()).orElseThrow(()->new ApiException(HttpStatus.UNAUTHORIZED,"User not found"));
    }
    private static ShopResponse toShop(BarberShop s) {return new ShopResponse(s.id,s.name,s.city,s.district,s.address,s.openingTime,s.closingTime);}
    private static ServiceResponse toService(ServiceOffering s) {return new ServiceResponse(s.getId(),s.getShop().getId(),s.getName(),s.durationMinutes,s.price);}
    private static StaffResponse toStaff(StaffMember m) {return new StaffResponse(m.id,m.shop.getId(),m.name,m.active,m.defaultStaff);}
}
