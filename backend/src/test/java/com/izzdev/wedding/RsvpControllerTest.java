package com.izzdev.wedding;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "app.admin-token=test-secret",
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.datasource.url=jdbc:h2:mem:testdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver"
})
@AutoConfigureMockMvc
class RsvpControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void acceptsValidRsvp() throws Exception {
        mockMvc.perform(post("/api/rsvps")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Tetamu","phone":"0123456789","attending":true,"pax":2,"message":"Tahniah"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.message").value("RSVP anda telah diterima."));
    }

    @Test
    void acceptsDeclinedRsvp() throws Exception {
        mockMvc.perform(post("/api/rsvps")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Tetamu","phone":"0123456789","attending":false,"pax":1,"message":"Maaf tidak dapat hadir"}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void rejectsBlankName() throws Exception {
        mockMvc.perform(post("/api/rsvps")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":" ","phone":"0123456789","attending":true,"pax":2,"message":""}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void protectsAdminEndpoints() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/admin/stats"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void exposesGuestCountInStats() throws Exception {
        mockMvc.perform(post("/api/rsvps")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Tetamu","phone":"0123456789","attending":true,"pax":3,"message":"Tahniah"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/admin/stats")
                        .header("X-Admin-Token", "test-secret"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.guests").isNumber());
    }

    @Test
    void listsPublicWishesWithoutContactDetails() throws Exception {
        mockMvc.perform(post("/api/rsvps")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Siti","phone":"0198887777","attending":true,"pax":1,"message":"Semoga bahagia selamanya"}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/rsvps")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Tanpa Ucapan","phone":"0198887777","attending":true,"pax":1,"message":""}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/wishes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Siti"))
                .andExpect(jsonPath("$[0].message").value("Semoga bahagia selamanya"))
                .andExpect(jsonPath("$[0].phone").doesNotExist());
    }

    @Test
    void exportsCsvForAdmin() throws Exception {
        mockMvc.perform(post("/api/rsvps")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Tetamu","phone":"0123456789","attending":true,"pax":2,"message":"Tahniah"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/admin/rsvps.csv")
                        .header("X-Admin-Token", "test-secret"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("text/csv;charset=UTF-8"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Tetamu")));
    }
}
