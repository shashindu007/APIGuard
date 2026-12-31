package lk.apiguard.clinic.familymember;

import static lk.apiguard.clinic.TestUsers.patientA;
import static lk.apiguard.clinic.TestUsers.patientB;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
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
class FamilyMemberTests {

    private static final String AMMA = """
            { "name": "Amma", "relationship": "PARENT", "birthYear": 1960, "note": "Allergic to dust" }""";
    private static final String CHANGED = """
            { "name": "Changed", "relationship": "OTHER", "birthYear": 1999, "note": "Changed" }""";

    @Autowired
    private MockMvc mockMvc;

    /** If this failed, "patient B was blocked" in the tests below would prove nothing. */
    @Test
    void aPatientCanUseTheirOwnFamilyMember() throws Exception {
        int id = create(patientA(), AMMA);

        mockMvc.perform(get("/family-members/{id}", id).with(patientA()))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        { "id": %d, "ownerId": 2, "name": "Amma", "relationship": "PARENT", "birthYear": 1960,
                          "note": "Allergic to dust" }""".formatted(id), JsonCompareMode.STRICT));
        mockMvc.perform(put("/family-members/{id}", id).with(patientA())
                        .contentType(MediaType.APPLICATION_JSON).content(CHANGED))
                .andExpect(status().isOk());
        mockMvc.perform(get("/family-members/{id}", id).with(patientA()))
                .andExpect(content().json("""
                        { "id": %d, "ownerId": 2, "name": "Changed", "relationship": "OTHER", "birthYear": 1999,
                          "note": "Changed" }""".formatted(id), JsonCompareMode.STRICT));
        mockMvc.perform(delete("/family-members/{id}", id).with(patientA())).andExpect(status().isNoContent());
        mockMvc.perform(get("/family-members/{id}", id).with(patientA())).andExpect(status().isNotFound());
    }

    @Test
    void anotherPatientCannotReadIt() throws Exception {
        int id = create(patientA(), AMMA);

        String notMine = mockMvc.perform(get("/family-members/{id}", id).with(patientB()))
                .andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString();
        String notThere = mockMvc.perform(get("/family-members/{id}", 999_999).with(patientB()))
                .andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString();

        // The same answer, so B cannot find out that A's record exists.
        assertThat(notMine).isEqualTo(notThere);
    }

    /** The 404 alone is not proof. A reads the record again to see that nothing changed. */
    @Test
    void anotherPatientCannotChangeIt() throws Exception {
        int id = create(patientA(), AMMA);
        String before = readAsA(id);

        mockMvc.perform(put("/family-members/{id}", id).with(patientB())
                        .contentType(MediaType.APPLICATION_JSON).content(CHANGED))
                .andExpect(status().isNotFound());

        assertThat(readAsA(id)).isEqualTo(before);
    }

    @Test
    void anotherPatientCannotDeleteIt() throws Exception {
        int id = create(patientA(), AMMA);
        String before = readAsA(id);

        mockMvc.perform(delete("/family-members/{id}", id).with(patientB())).andExpect(status().isNotFound());

        assertThat(readAsA(id)).isEqualTo(before);
    }

    @Test
    void theListShowsOnlyMyOwnFamilyMembers() throws Exception {
        int idOfA = create(patientA(), AMMA);
        int idOfB = create(patientB(), AMMA);

        mockMvc.perform(get("/family-members").with(patientB()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(idOfB)))
                .andExpect(jsonPath("$[*].id", not(hasItem(idOfA))))
                .andExpect(jsonPath("$[*].ownerId", not(hasItem(2))));
    }

    @Test
    void theOwnerInTheRequestIsIgnored() throws Exception {
        String asA = """
                { "id": 777777, "ownerId": 2, "name": "Amma", "relationship": "PARENT" }""";
        int id = create(patientB(), asA);

        assertThat(id).isNotEqualTo(777_777);
        mockMvc.perform(put("/family-members/{id}", id).with(patientB())
                        .contentType(MediaType.APPLICATION_JSON).content(asA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.ownerId").value(3));
    }

    @Test
    void emptyOptionalFieldsAreLeftOut() throws Exception {
        int id = create(patientA(), """
                { "name": "Amma", "relationship": "PARENT" }""");

        assertThat(readAsA(id)).doesNotContain("birthYear", "note");
    }

    @Test
    void acceptsTheLongestTextsAndTheFirstAndLastYear() throws Exception {
        create(patientA(), member("x".repeat(100), 1900, "y".repeat(200)));
        create(patientA(), member("x", 2026, ""));
    }

    @Test
    void refusesValuesThatAreJustOutsideTheLimits() throws Exception {
        postAs(patientA(), member("x".repeat(101), 1960, ""), 400);
        postAs(patientA(), member("x", 1960, "y".repeat(201)), 400);
        postAs(patientA(), member("x", 1899, ""), 400);
        postAs(patientA(), member("x", 2027, ""), 400);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            """
            { "relationship": "PARENT" }""",
            """
            { "name": "Amma" }""",
            """
            { "name": " ", "relationship": "PARENT" }""",
            """
            { "name": "Amma", "relationship": "FRIEND" }"""
    })
    void refusesWrongInput(String body) throws Exception {
        postAs(patientA(), body, 400);

        int id = create(patientA(), AMMA);
        mockMvc.perform(put("/family-members/{id}", id).with(patientA())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    private int create(RequestPostProcessor user, String body) throws Exception {
        return JsonPath.read(postAs(user, body, 201), "$.id");
    }

    private String postAs(RequestPostProcessor user, String body, int expectedStatus) throws Exception {
        return mockMvc.perform(post("/family-members").with(user)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsString();
    }

    private String readAsA(int id) throws Exception {
        return mockMvc.perform(get("/family-members/{id}", id).with(patientA()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private static String member(String name, int birthYear, String note) {
        return """
                { "name": "%s", "relationship": "CHILD", "birthYear": %d, "note": "%s" }"""
                .formatted(name, birthYear, note);
    }
}
