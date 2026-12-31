package lk.apiguard.clinic.user;

import static lk.apiguard.clinic.TestUsers.admin;
import static lk.apiguard.clinic.TestUsers.patientA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AdminTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void theAdminSeesAllUsersWithoutTheirPasswords() throws Exception {
        String answer = mockMvc.perform(get("/admin/users").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].email",
                        hasItems("admin@example.com", "patient.a@example.com", "patient.b@example.com")))
                // Exactly id, email, name and role.
                .andExpect(jsonPath("$[*]", everyItem(aMapWithSize(4))))
                .andReturn().getResponse().getContentAsString();

        // Every BCrypt hash starts with this text.
        assertThat(answer).doesNotContain("$2a$");
    }

    /** 403 and not 404: this page is no secret, but a patient may not use it. */
    @Test
    void aPatientIsRefused() throws Exception {
        mockMvc.perform(get("/admin/users").with(patientA())).andExpect(status().isForbidden());
    }
}
