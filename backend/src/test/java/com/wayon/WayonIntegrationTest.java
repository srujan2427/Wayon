package com.wayon;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class WayonIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper mapper = new ObjectMapper();

    private static final String UNIQUE_SUFFIX = String.valueOf(System.currentTimeMillis() % 10000000L);
    private static final String TEST_EMAIL = "rider_" + UNIQUE_SUFFIX + "@wayon-test.in";
    private static final String TEST_MOBILE = "98" + String.format("%08d", Math.abs(UNIQUE_SUFFIX.hashCode()) % 100000000);
    private static final String INITIAL_PW = "Wayon@2026";
    private static final String UPDATED_PW = "WayonNew@2026";

    private static String jwtToken;
    private static Long firstBookingId;
    private static Long secondBookingId;
    private static Long trustedContactId;

    @Test
    @Order(1)
    void healthAndReferenceDataShouldLoad() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.database").value("CONNECTED"));

        mockMvc.perform(get("/api/locations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").isNotEmpty());

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7));
    }

    @Test
    @Order(2)
    void invalidRegistrationShouldBeRejected() throws Exception {
        // Weak password & invalid mobile & mismatch
        Map<String, Object> badPayload = Map.of(
                "fullName", "Bad User",
                "email", "not-an-email",
                "mobileNumber", "12345",
                "password", "weak",
                "confirmPassword", "weak2"
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(badPayload)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    @Order(3)
    void registerUserAndPreventDuplicates() throws Exception {
        Map<String, Object> payload = Map.of(
                "fullName", "Aarav Test",
                "email", TEST_EMAIL,
                "mobileNumber", TEST_MOBILE,
                "password", INITIAL_PW,
                "confirmPassword", INITIAL_PW
        );
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(payload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value(TEST_EMAIL))
                .andReturn();

        JsonNode body = mapper.readTree(res.getResponse().getContentAsString());
        jwtToken = body.get("token").asText();
        assertThat(body.get("user").has("passwordHash")).isFalse();

        // Duplicate email rejected
        Map<String, Object> dupEmail = Map.of(
                "fullName", "Dup Email",
                "email", TEST_EMAIL,
                "mobileNumber", "9711111111",
                "password", INITIAL_PW,
                "confirmPassword", INITIAL_PW
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(dupEmail)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_EMAIL"));

        // Duplicate mobile rejected
        Map<String, Object> dupMobile = Map.of(
                "fullName", "Dup Mobile",
                "email", "other_" + UNIQUE_SUFFIX + "@wayon-test.in",
                "mobileNumber", TEST_MOBILE,
                "password", INITIAL_PW,
                "confirmPassword", INITIAL_PW
        );
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(dupMobile)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_MOBILE"));
    }

    @Test
    @Order(4)
    void protectedEndpointRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @Order(5)
    void loginWithEmailMobileAndRejectInvalid() throws Exception {
        // Invalid password
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "identifier", TEST_EMAIL,
                                "password", "Wrong@999"
                        ))))
                .andExpect(status().isUnauthorized());

        // Login with email
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "identifier", TEST_EMAIL,
                                "password", INITIAL_PW
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        // Login with mobile
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "identifier", TEST_MOBILE,
                                "password", INITIAL_PW
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        jwtToken = mapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    @Order(6)
    void fareEstimationRejectsIdenticalLocationsAndAppliesPromo() throws Exception {
        // Same pickup & destination rejected
        Map<String, Object> sameLoc = Map.of(
                "pickupName", "Majestic",
                "pickupLat", 12.9767,
                "pickupLng", 77.5713,
                "destinationName", "Majestic",
                "destinationLat", 12.9767,
                "destinationLng", 77.5713
        );
        mockMvc.perform(post("/api/fares/estimate")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(sameLoc)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SAME_LOCATION"));

        // Valid fare estimate with WAYON10
        Map<String, Object> validReq = Map.of(
                "pickupName", "Majestic",
                "pickupLat", 12.9767,
                "pickupLng", 77.5713,
                "destinationName", "Whitefield",
                "destinationLat", 12.9698,
                "destinationLng", 77.7499,
                "promoCode", "WAYON10"
        );
        MvcResult r1 = mockMvc.perform(post("/api/fares/estimate")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(validReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories.length()").value(7))
                .andExpect(jsonPath("$.categories[2].promoApplied").value(true))
                .andReturn();

        MvcResult r2 = mockMvc.perform(post("/api/fares/estimate")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(validReq)))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(r1.getResponse().getContentAsString()).isEqualTo(r2.getResponse().getContentAsString());
    }

    @Test
    @Order(7)
    void bookingCreationIdempotencyDriverDispatchAndCompletion() throws Exception {
        String idempKey = "book-" + UUID.randomUUID();
        Map<String, Object> req = Map.of(
                "pickupName", "MG Road",
                "pickupLat", 12.9756,
                "pickupLng", 77.6066,
                "destinationName", "Koramangala",
                "destinationLat", 12.9352,
                "destinationLng", 77.6245,
                "categoryCode", "MINI",
                "paymentMethod", "UPI",
                "promoCode", "FIRST20",
                "idempotencyKey", idempKey
        );

        MvcResult res1 = mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rideStatus").value("DRIVER_ASSIGNED"))
                .andExpect(jsonPath("$.driver.fullName").isNotEmpty())
                .andExpect(jsonPath("$.vehicle.registrationNumber").isNotEmpty())
                .andReturn();

        JsonNode b1 = mapper.readTree(res1.getResponse().getContentAsString());
        firstBookingId = b1.get("id").asLong();

        // Duplicate booking with same idempotencyKey returns exact same booking
        MvcResult res2 = mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        assertThat(mapper.readTree(res2.getResponse().getContentAsString()).get("id").asLong()).isEqualTo(firstBookingId);

        // Simulated UPI failure recorded, then retry succeeds, then duplicate payment rejected
        mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "bookingId", firstBookingId,
                                "paymentMethod", "UPI",
                                "simulateFailure", true,
                                "idempotencyKey", "pay-fail-" + UUID.randomUUID()
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"));

        mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "bookingId", firstBookingId,
                                "paymentMethod", "UPI",
                                "simulateFailure", false,
                                "idempotencyKey", "pay-ok-" + UUID.randomUUID()
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"));

        // Duplicate payment attempt rejected
        mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "bookingId", firstBookingId,
                                "paymentMethod", "CASH",
                                "simulateFailure", false,
                                "idempotencyKey", "pay-dup-" + UUID.randomUUID()
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_PAYMENT"));

        // Advance status through lifecycle to RIDE_COMPLETED
        mockMvc.perform(post("/api/bookings/" + firstBookingId + "/advance")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rideStatus").value("DRIVER_ARRIVING"));
        mockMvc.perform(post("/api/bookings/" + firstBookingId + "/advance")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rideStatus").value("DRIVER_ARRIVED"));
        mockMvc.perform(post("/api/bookings/" + firstBookingId + "/advance")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rideStatus").value("RIDE_STARTED"));
        mockMvc.perform(post("/api/bookings/" + firstBookingId + "/advance")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rideStatus").value("RIDE_COMPLETED"));

        // Cannot cancel a completed ride
        mockMvc.perform(post("/api/bookings/" + firstBookingId + "/cancel")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Late cancel\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CANNOT_CANCEL_COMPLETED"));
    }

    @Test
    @Order(8)
    void walletInsufficientBalanceTopUpPaymentAndRefundOnCancel() throws Exception {
        // Create second booking (Sedan)
        MvcResult res = mockMvc.perform(post("/api/bookings")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "pickupName", "Indiranagar",
                                "pickupLat", 12.9784,
                                "pickupLng", 77.6408,
                                "destinationName", "Hebbal",
                                "destinationLat", 13.0358,
                                "destinationLng", 77.5970,
                                "categoryCode", "SEDAN",
                                "paymentMethod", "WALLET",
                                "idempotencyKey", "book2-" + UUID.randomUUID()
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode b2 = mapper.readTree(res.getResponse().getContentAsString());
        secondBookingId = b2.get("id").asLong();
        double finalFare = b2.get("finalFare").asDouble();

        // Insufficient wallet balance rejected
        mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "bookingId", secondBookingId,
                                "paymentMethod", "WALLET",
                                "simulateFailure", false,
                                "idempotencyKey", "wpay-fail-" + UUID.randomUUID()
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_WALLET_BALANCE"));

        // Simulated wallet top-up Rs 1000
        mockMvc.perform(post("/api/wallet/topup")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "amount", 1000.00,
                                "idempotencyKey", "topup-" + UUID.randomUUID()
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1000.00));

        // Now Wallet payment succeeds
        mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "bookingId", secondBookingId,
                                "paymentMethod", "WALLET",
                                "simulateFailure", false,
                                "idempotencyKey", "wpay-ok-" + UUID.randomUUID()
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"));

        // Cancel ride -> refunds wallet back to 1000.00
        mockMvc.perform(post("/api/bookings/" + secondBookingId + "/cancel")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Testing wallet refund\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rideStatus").value("RIDE_CANCELLED"))
                .andExpect(jsonPath("$.paymentStatus").value("REFUNDED"));

        MvcResult walletAfter = mockMvc.perform(get("/api/wallet")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andReturn();
        double balAfter = mapper.readTree(walletAfter.getResponse().getContentAsString()).get("balance").asDouble();
        assertThat(balAfter).isEqualTo(1000.00);
        assertThat(finalFare).isGreaterThan(0);
    }

    @Test
    @Order(9)
    void rideHistoryProfileSafetyContactsAndLogoutInvalidation() throws Exception {
        // Ride history filter
        mockMvc.perform(get("/api/bookings?status=COMPLETED")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Trusted contacts CRUD
        MvcResult tcRes = mockMvc.perform(post("/api/safety/contacts")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "name", "Priya Test",
                                "phone", "9845099887",
                                "relationship", "Sister"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        trustedContactId = mapper.readTree(tcRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/safety/contacts/" + trustedContactId)
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "name", "Priya Updated",
                                "phone", "9845099887",
                                "relationship", "Sister"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Priya Updated"));

        mockMvc.perform(delete("/api/safety/contacts/" + trustedContactId)
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk());

        // Profile update & password change
        mockMvc.perform(put("/api/profile")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "fullName", "Aarav Updated",
                                "email", TEST_EMAIL,
                                "mobileNumber", TEST_MOBILE
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Aarav Updated"));

        mockMvc.perform(put("/api/profile/password")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "currentPassword", INITIAL_PW,
                                "newPassword", UPDATED_PW,
                                "confirmPassword", UPDATED_PW
                        ))))
                .andExpect(status().isOk());

        // Logout invalidates token on server
        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/profile")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isUnauthorized());

        // New password works for login
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "identifier", TEST_EMAIL,
                                "password", UPDATED_PW
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }
}
