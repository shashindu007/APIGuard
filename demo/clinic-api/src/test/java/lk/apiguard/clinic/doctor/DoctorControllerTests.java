package lk.apiguard.clinic.doctor;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class DoctorControllerTests {

    @Autowired
    private MockMvc mockMvc;

    /** STRICT also fails when the order is different or an extra field appears. */
    @Test
    void returnsTheThreeSeedDoctorsInOrder() throws Exception {
        mockMvc.perform(get("/doctors"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [
                          { "id": 1, "name": "Dr. Perera", "speciality": "General Practice" },
                          { "id": 2, "name": "Dr. Fernando", "speciality": "Cardiology" },
                          { "id": 3, "name": "Dr. Nazeer", "speciality": "Dermatology" }
                        ]
                        """, JsonCompareMode.STRICT));
    }
}
