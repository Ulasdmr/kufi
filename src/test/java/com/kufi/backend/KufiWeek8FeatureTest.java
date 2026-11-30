package com.kufi.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kufi.backend.appointment.*;
import com.kufi.backend.shop.*;
import com.kufi.backend.user.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc
class KufiWeek8FeatureTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired AppointmentRepository appointments;
    @Autowired ReviewRepository reviews;
    @Autowired ServiceOfferingRepository services;
    @Autowired StaffMemberRepository staff;
    @Autowired BarberShopRepository shops;
    @Autowired UserRepository users;

    private String ownerToken,customerToken,otherToken;
    private long shopId,serviceId,defaultStaffId;

    @BeforeEach void setup() throws Exception {
        reviews.deleteAll();appointments.deleteAll();services.deleteAll();shops.deleteAll();users.deleteAll();
        ownerToken=register("owner-w8@test.local","BARBER");
        customerToken=register("customer-w8@test.local","CUSTOMER");
        otherToken=register("other-w8@test.local","CUSTOMER");
        MvcResult created=postJson("/api/v1/shops",ownerToken,
                Map.of("name","Kufi Gungoren Studio","city","Istanbul","district","Gungoren",
                       "address","Test Street","openingTime","09:00","closingTime","18:00"));
        assertEquals(201,created.getResponse().getStatus());
        shopId=body(created).get("shopId").asLong();
        MvcResult offer=postJson("/api/v1/shops/"+shopId+"/services",ownerToken,
                Map.of("name","Haircut","durationMinutes",45,"price",350));
        assertEquals(201,offer.getResponse().getStatus());
        serviceId=body(offer).get("serviceId").asLong();
        MvcResult members=mvc.perform(get("/api/v1/shops/"+shopId+"/staff")).andReturn();
        assertEquals(200,members.getResponse().getStatus());
        defaultStaffId=body(members).get(0).get("staffId").asLong();
    }

    @Test void W8_01_nameAndDistrictSearchAndCaseInsensitive() throws Exception {
        mvc.perform(get("/api/v1/shops").param("name","gUngOren"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].shopId").value((int) shopId));
        mvc.perform(get("/api/v1/shops").param("district","GUNGOREN").param("name","studio"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("Kufi Gungoren Studio"));
        mvc.perform(get("/api/v1/shops").param("district","GUNGOREN").param("name","not-present"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test void W8_02_onlyOwnerCanAddStaffAndPublicCanList() throws Exception {
        assertEquals(403,postJson("/api/v1/shops/"+shopId+"/staff",customerToken,
                Map.of("name","Unauthorized employee")).getResponse().getStatus());
        MvcResult created=postJson("/api/v1/shops/"+shopId+"/staff",ownerToken,Map.of("name","Murat"));
        assertEquals(201,created.getResponse().getStatus());
        assertFalse(body(created).get("defaultStaff").asBoolean());
        mvc.perform(get("/api/v1/shops/"+shopId+"/staff"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
    }

    @Test void W8_03_slotsHideOccupiedTimesAndRestoreAfterCancel() throws Exception {
        LocalDate date=LocalDate.now().plusDays(7);
        String url=slotUrl(date,defaultStaffId);
        MvcResult original=mvc.perform(get(url)).andReturn();
        assertEquals(200,original.getResponse().getStatus());
        assertTrue(hasSlot(body(original),date.atTime(14,0).toString()));
        MvcResult created=book(customerToken,defaultStaffId,date.atTime(14,0));
        assertEquals(201,created.getResponse().getStatus());
        assertFalse(hasSlot(body(mvc.perform(get(url)).andReturn()),date.atTime(14,0).toString()));
        assertFalse(hasSlot(body(mvc.perform(get(url)).andReturn()),date.atTime(14,30).toString()));
        long id=body(created).get("appointmentId").asLong();
        mvc.perform(patch("/api/v1/appointments/"+id+"/cancel")
                .header("Authorization","Bearer "+customerToken)).andExpect(status().isOk());
        assertTrue(hasSlot(body(mvc.perform(get(url)).andReturn()),date.atTime(14,0).toString()));
    }

    @Test void W8_04_sameTimeDifferentStaffSucceedsButSameStaffConflicts() throws Exception {
        long second=addStaff("Murat");
        LocalDateTime at=LocalDate.now().plusDays(10).atTime(14,0);
        assertEquals(201,book(customerToken,defaultStaffId,at).getResponse().getStatus());
        assertEquals(201,book(otherToken,second,at).getResponse().getStatus());
        assertEquals(409,book(otherToken,defaultStaffId,at).getResponse().getStatus());
        assertEquals(2,appointments.count());
    }

    @Test void W8_05_rescheduleRequiresOwnershipAndRejectsCollisions() throws Exception {
        LocalDate date=LocalDate.now().plusDays(9);
        MvcResult first=book(customerToken,defaultStaffId,date.atTime(11,0));
        assertEquals(201,first.getResponse().getStatus());
        long id=body(first).get("appointmentId").asLong();
        assertEquals(201,book(otherToken,defaultStaffId,date.atTime(12,0)).getResponse().getStatus());
        String url="/api/v1/appointments/"+id+"/reschedule";
        assertEquals(403,patchJson(url,otherToken,Map.of("startTime",date.atTime(15,0).toString())).getResponse().getStatus());
        assertEquals(409,patchJson(url,customerToken,Map.of("startTime",date.atTime(12,0).toString())).getResponse().getStatus());
        MvcResult rescheduled=patchJson(url,customerToken,Map.of("startTime",date.atTime(15,0).toString()));
        assertEquals(200,rescheduled.getResponse().getStatus());
        assertTrue(body(rescheduled).get("endTime").asText().contains("15:45"));
        assertEquals(201,book(otherToken,defaultStaffId,date.atTime(11,0)).getResponse().getStatus());
        mvc.perform(patch("/api/v1/appointments/"+id+"/cancel")
                .header("Authorization","Bearer "+customerToken)).andExpect(status().isOk());
        assertEquals(409,patchJson(url,customerToken,Map.of("startTime",date.atTime(16,0).toString())).getResponse().getStatus());
    }

    @Test void W8_06_staffDeactivationBlocksNewBookings() throws Exception {
        long second=addStaff("Murat");
        String url="/api/v1/shops/"+shopId+"/staff/"+second;
        assertEquals(403,patchJson(url,customerToken,Map.of("name","Murat","active",false)).getResponse().getStatus());
        assertEquals(200,patchJson(url,ownerToken,Map.of("name","Murat","active",false)).getResponse().getStatus());
        assertEquals(409,book(customerToken,second,LocalDate.now().plusDays(7).atTime(14,0)).getResponse().getStatus());
        mvc.perform(get(slotUrl(LocalDate.now().plusDays(7),second))).andExpect(status().isConflict());
    }

    @Test void W8_07_reviewOnlyAfterCompletedVisitAndNoDuplicates() throws Exception {
        long futureId=body(book(customerToken,defaultStaffId,LocalDate.now().plusDays(7).atTime(14,0)))
                .get("appointmentId").asLong();
        assertEquals(409,postJson("/api/v1/appointments/"+futureId+"/review",customerToken,
                Map.of("stars",5,"comment","Great visit")).getResponse().getStatus());
        UserAccount customer=users.findByEmailIgnoreCase("customer-w8@test.local").orElseThrow();
        BarberShop shop=shops.findById(shopId).orElseThrow();
        ServiceOffering offer=services.findById(serviceId).orElseThrow();
        StaffMember member=staff.findById(defaultStaffId).orElseThrow();
        Appointment completed=appointments.save(new Appointment(customer,shop,offer,member,
                LocalDate.now().minusDays(2).atTime(14,0),LocalDate.now().minusDays(2).atTime(14,45)));
        String url="/api/v1/appointments/"+completed.id+"/review";
        assertEquals(403,postJson(url,otherToken,Map.of("stars",5,"comment","Not my visit")).getResponse().getStatus());
        assertEquals(400,postJson(url,customerToken,Map.of("stars",6,"comment","Wrong stars")).getResponse().getStatus());
        assertEquals(201,postJson(url,customerToken,Map.of("stars",5,"comment","Great service")).getResponse().getStatus());
        assertEquals(409,postJson(url,customerToken,Map.of("stars",4,"comment","Second review")).getResponse().getStatus());
        mvc.perform(get("/api/v1/shops/"+shopId+"/reviews"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].stars").value(5));
    }

    @Test void W8_10_ownerDashboardShowsOnlyTheirShops() throws Exception {
        mvc.perform(get("/api/v1/shops/mine").header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].shopId").value((int) shopId));
        mvc.perform(get("/api/v1/shops/mine").header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/shops/mine"))
                .andExpect(status().isUnauthorized());
    }

    @Test void W8_09_responsiveWebPageIsPublic() throws Exception {
        // Spring MVC forwards the welcome page; MockMvc does not follow it automatically.
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(forwardedUrl("index.html"));
        mvc.perform(get("/index.html")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Kufi")));
        mvc.perform(get("/app.js")).andExpect(status().isOk());
        mvc.perform(get("/styles.css")).andExpect(status().isOk());
    }

    @Test void W8_08_securityAndBoundaryValidation() throws Exception {
        mvc.perform(get("/api/v1/shops/"+shopId+"/slots").param("serviceId",String.valueOf(serviceId))
                .param("date",LocalDate.now().minusDays(1).toString())).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/shops/"+shopId+"/slots").param("serviceId",String.valueOf(serviceId))
                .param("date",LocalDate.now().plusDays(6).toString()).param("staffId","999999"))
                .andExpect(status().isNotFound());
        assertEquals(400,postJson("/api/v1/shops/"+shopId+"/staff",ownerToken,
                Map.of("name"," ")).getResponse().getStatus());
        assertEquals(401,postJson("/api/v1/appointments",null,
                Map.of("shopId",shopId,"serviceId",serviceId,"startTime",LocalDate.now().plusDays(8).atTime(14,0).toString()))
                .getResponse().getStatus());
    }

    private long addStaff(String name) throws Exception {
        MvcResult result=postJson("/api/v1/shops/"+shopId+"/staff",ownerToken,Map.of("name",name));
        assertEquals(201,result.getResponse().getStatus());
        return body(result).get("staffId").asLong();
    }
    private boolean hasSlot(JsonNode response,String isoStart) {
        for(JsonNode node: response) if(LocalDateTime.parse(node.get("startTime").asText()).equals(LocalDateTime.parse(isoStart))) return true;
        return false;
    }
    private String slotUrl(LocalDate day,long memberId) {
        return "/api/v1/shops/"+shopId+"/slots?serviceId="+serviceId+"&staffId="+memberId+"&date="+day;
    }
    private String register(String email,String role) throws Exception {
        MvcResult created=postJson("/api/v1/auth/register",null,
                Map.of("email",email,"password","TestPassword123!","phone","5551112233","role",role));
        assertEquals(201,created.getResponse().getStatus());
        return body(created).get("accessToken").asText();
    }
    private MvcResult book(String token,Long staffId,LocalDateTime start) throws Exception {
        return postJson("/api/v1/appointments",token,
                Map.of("shopId",shopId,"serviceId",serviceId,"staffId",staffId,"startTime",start.toString()));
    }
    private MvcResult postJson(String url,String token,Object payload) throws Exception {
        return perform(post(url).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsBytes(payload)),token);
    }
    private MvcResult patchJson(String url,String token,Object payload) throws Exception {
        return perform(patch(url).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsBytes(payload)),token);
    }
    private MvcResult perform(MockHttpServletRequestBuilder builder,String token) throws Exception {
        if(token!=null) builder.header("Authorization","Bearer "+token);
        return mvc.perform(builder).andReturn();
    }
    private JsonNode body(MvcResult r) throws Exception {
        return mapper.readTree(r.getResponse().getContentAsString());
    }
}
