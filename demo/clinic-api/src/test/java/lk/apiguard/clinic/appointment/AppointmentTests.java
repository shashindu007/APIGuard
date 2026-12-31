package lk.apiguard.clinic.appointment;

import static lk.apiguard.clinic.TestUsers.patientA;
import static lk.apiguard.clinic.TestUsers.patientB;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
class AppointmentTests {

    private static final String CHECK_UP = """
            { "doctorId": 1, "date": "2027-02-01", "note": "Check-up" }""";
    private static final String CHANGED = """
            { "doctorId": 2, "date": "2027-03-01", "note": "Changed" }""";

    @Autowired
    private MockMvc mockMvc;

    /** If this failed, "patient B was blocked" in the tests below would prove nothing. */
    @Test
    void aPatientCanUseTheirOwnAppointment() throws Exception {
        int id = create(patientA(), CHECK_UP);

        mockMvc.perform(get("/appointments/{id}", id).with(patientA()))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        { "id": %d, "ownerId": 2, "doctorId": 1, "date": "2027-02-01", "note": "Check-up" }"""
                        .formatted(id), JsonCompareMode.STRICT));
        mockMvc.perform(put("/appointments/{id}", id).with(patientA())
                        .contentType(MediaType.APPLICATION_JSON).content(CHANGED))
                .andExpect(status().isOk());
        mockMvc.perform(get("/appointments/{id}", id).with(patientA()))
                .andExpect(content().json("""
                        { "id": %d, "ownerId": 2, "doctorId": 2, "date": "2027-03-01", "note": "Changed" }"""
                        .formatted(id), JsonCompareMode.STRICT));
        mockMvc.perform(delete("/appointments/{id}", id).with(patientA())).andExpect(status().isNoContent());
        mockMvc.perform(get("/appointments/{id}", id).with(patientA())).andExpect(status().isNotFound());
    }

    @Test
    void anotherPatientCannotReadIt() throws Exception {
        int id = create(patientA(), CHECK_UP);

        String notMine = mockMvc.perform(get("/appointments/{id}", id).with(patientB()))
                .andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString();
        String notThere = mockMvc.perform(get("/appointments/{id}", 999_999).with(patientB()))
                .andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString();

        // The same answer, so B cannot find out that A's appointment exists.
        assertThat(notMine).isEqualTo(notThere);
    }

    /** The 404 alone is not proof. A reads the appointment again to see that nothing changed. */
    @Test
    void anotherPatientCannotChangeIt() throws Exception {
        int id = create(patientA(), CHECK_UP);
        String before = readAsA(id);

        mockMvc.perform(put("/appointments/{id}", id).with(patientB())
                        .contentType(MediaType.APPLICATION_JSON).content(CHANGED))
                .andExpect(status().isNotFound());

        assertThat(readAsA(id)).isEqualTo(before);
    }

    @Test
    void anotherPatientCannotDeleteIt() throws Exception {
        int id = create(patientA(), CHECK_UP);
        String before = readAsA(id);

        mockMvc.perform(delete("/appointments/{id}", id).with(patientB())).andExpect(status().isNotFound());

        assertThat(readAsA(id)).isEqualTo(before);
    }

    @Test
    void theListShowsOnlyMyOwnAppointments() throws Exception {
        int idOfA = create(patientA(), CHECK_UP);
        int idOfB = create(patientB(), CHECK_UP);

        mockMvc.perform(get("/appointments").with(patientB()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(idOfB)))
                .andExpect(jsonPath("$[*].id", not(hasItem(idOfA))))
                .andExpect(jsonPath("$[*].ownerId", not(hasItem(2))));
    }

    @Test
    void theSearchWorksOnlyWithMyOwnId() throws Exception {
        int idOfA = create(patientA(), CHECK_UP);

        mockMvc.perform(get("/appointments/search?patientId=2").with(patientA()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(idOfA)))
                .andExpect(jsonPath("$[*].ownerId", everyItem(is(2))));
        mockMvc.perform(get("/appointments/search?patientId=2").with(patientB()))
                .andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/appointments/search", "/appointments/search?patientId=abc"})
    void theSearchNeedsANumber(String address) throws Exception {
        mockMvc.perform(get(address).with(patientA())).andExpect(status().isBadRequest());
    }

    @Test
    void theOwnerInTheRequestIsIgnored() throws Exception {
        String asA = """
                { "id": 777777, "ownerId": 2, "doctorId": 1, "date": "2027-02-01" }""";
        int id = create(patientB(), asA);

        assertThat(id).isNotEqualTo(777_777);
        mockMvc.perform(put("/appointments/{id}", id).with(patientB())
                        .contentType(MediaType.APPLICATION_JSON).content(asA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.ownerId").value(3));
    }

    @Test
    void anEmptyNoteIsLeftOut() throws Exception {
        int id = create(patientA(), """
                { "doctorId": 1, "date": "2027-02-01" }""");

        assertThat(readAsA(id)).doesNotContain("note");
    }

    /** APIGuard creates many test records with the same values. */
    @Test
    void twoAppointmentsMayHaveTheSameDoctorAndDate() throws Exception {
        assertThat(create(patientA(), CHECK_UP)).isNotEqualTo(create(patientA(), CHECK_UP));
    }

    @Test
    void theNoteMayHave200Letters() throws Exception {
        create(patientA(), withNote("x".repeat(200)));
        postAs(patientA(), withNote("x".repeat(201)), 400);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            """
            { "doctorId": 1 }""",
            """
            { "date": "2027-02-01" }""",
            """
            { "doctorId": 1, "date": "2027-02-31" }""",
            """
            { "doctorId": 999, "date": "2027-02-01" }"""
    })
    void refusesWrongInput(String body) throws Exception {
        postAs(patientA(), body, 400);

        int id = create(patientA(), CHECK_UP);
        mockMvc.perform(put("/appointments/{id}", id).with(patientA())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anIdThatIsNotANumberIsABadRequest() throws Exception {
        mockMvc.perform(get("/appointments/abc").with(patientA())).andExpect(status().isBadRequest());
    }

    private int create(RequestPostProcessor user, String body) throws Exception {
        return JsonPath.read(postAs(user, body, 201), "$.id");
    }

    private String postAs(RequestPostProcessor user, String body, int expectedStatus) throws Exception {
        return mockMvc.perform(post("/appointments").with(user).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsString();
    }

    private String readAsA(int id) throws Exception {
        return mockMvc.perform(get("/appointments/{id}", id).with(patientA()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private static String withNote(String note) {
        return """
                { "doctorId": 1, "date": "2027-02-01", "note": "%s" }""".formatted(note);
    }
}
