package lk.apiguard.clinic.report;

import static lk.apiguard.clinic.TestUsers.patientA;
import static lk.apiguard.clinic.TestUsers.patientB;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
class ReportTests {

    private static final String BLOOD_TEST = """
            { "title": "Blood test", "content": "All values are normal." }""";

    @Autowired
    private MockMvc mockMvc;

    /** If this failed, "patient B was blocked" in the tests below would prove nothing. */
    @Test
    void aPatientCanUseTheirOwnReport() throws Exception {
        int id = create(patientA(), BLOOD_TEST);

        mockMvc.perform(get("/reports/{id}", id).with(patientA()))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        { "id": %d, "ownerId": 2, "title": "Blood test", "content": "All values are normal." }"""
                        .formatted(id), JsonCompareMode.STRICT));
        mockMvc.perform(delete("/reports/{id}", id).with(patientA())).andExpect(status().isNoContent());
        mockMvc.perform(get("/reports/{id}", id).with(patientA())).andExpect(status().isNotFound());
    }

    @Test
    void anotherPatientCannotReadIt() throws Exception {
        int id = create(patientA(), BLOOD_TEST);

        String notMine = mockMvc.perform(get("/reports/{id}", id).with(patientB()))
                .andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString();
        String notThere = mockMvc.perform(get("/reports/{id}", 999_999).with(patientB()))
                .andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString();

        // The same answer, so B cannot find out that A's report exists.
        assertThat(notMine).isEqualTo(notThere);
    }

    /** The 404 alone is not proof. A reads the report again to see that it is still there. */
    @Test
    void anotherPatientCannotDeleteIt() throws Exception {
        int id = create(patientA(), BLOOD_TEST);

        mockMvc.perform(delete("/reports/{id}", id).with(patientB())).andExpect(status().isNotFound());

        mockMvc.perform(get("/reports/{id}", id).with(patientA()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Blood test"));
    }

    @Test
    void theListShowsOnlyMyOwnReports() throws Exception {
        int idOfA = create(patientA(), BLOOD_TEST);
        int idOfB = create(patientB(), BLOOD_TEST);

        mockMvc.perform(get("/reports").with(patientB()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(idOfB)))
                .andExpect(jsonPath("$[*].id", not(hasItem(idOfA))))
                .andExpect(jsonPath("$[*].ownerId", not(hasItem(2))));
    }

    @Test
    void theOwnerInTheRequestIsIgnored() throws Exception {
        String answer = postAs(patientB(), """
                { "id": 777777, "ownerId": 2, "title": "Blood test", "content": "Normal." }""", 201);

        assertThat(JsonPath.<Integer>read(answer, "$.id")).isNotEqualTo(777_777);
        assertThat(JsonPath.<Integer>read(answer, "$.ownerId")).isEqualTo(3);
    }

    @Test
    void acceptsTheLongestTextsAndRefusesOneLetterMore() throws Exception {
        create(patientA(), report("x".repeat(100), "y".repeat(2000)));
        postAs(patientA(), report("x".repeat(101), "y"), 400);
        postAs(patientA(), report("x", "y".repeat(2001)), 400);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            """
            { "title": "Blood test" }""",
            """
            { "content": "Normal." }""",
            """
            { "title": " ", "content": "Normal." }"""
    })
    void refusesWrongInput(String body) throws Exception {
        postAs(patientA(), body, 400);
    }

    private int create(RequestPostProcessor user, String body) throws Exception {
        return JsonPath.read(postAs(user, body, 201), "$.id");
    }

    private String postAs(RequestPostProcessor user, String body, int expectedStatus) throws Exception {
        return mockMvc.perform(post("/reports").with(user).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsString();
    }

    private static String report(String title, String content) {
        return """
                { "title": "%s", "content": "%s" }""".formatted(title, content);
    }
}
