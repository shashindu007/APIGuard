package lk.apiguard.clinic.bug;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest(properties = "clinic.demo-key=test-only-key")
@AutoConfigureMockMvc
class DemoBugsTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BugSwitches switches;

    @BeforeEach
    void startWithOneBug() {
        switches.set("B04");
    }

    @Test
    void theKeyTurnsBugsOnAndOffWithoutARestart() throws Exception {
        mockMvc.perform(changeTo("B08, B01").header("X-Demo-Key", "test-only-key"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        { "on": ["B01", "B08"] }""", JsonCompareMode.STRICT));
        assertThat(switches.allThatAreOn()).containsExactly(Bug.B01, Bug.B08);

        mockMvc.perform(changeTo("none").header("X-Demo-Key", "test-only-key"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        { "on": [] }""", JsonCompareMode.STRICT));
        assertThat(switches.allThatAreOn()).isEmpty();
    }

    @Test
    void withoutTheRightKeyNothingChanges() throws Exception {
        mockMvc.perform(changeTo("none")).andExpect(status().isForbidden());
        mockMvc.perform(changeTo("none").header("X-Demo-Key", "")).andExpect(status().isForbidden());
        mockMvc.perform(changeTo("none").header("X-Demo-Key", "wrong")).andExpect(status().isForbidden());

        assertThat(switches.allThatAreOn()).containsExactly(Bug.B04);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            """
            { "bugs": "B99" }""",
            """
            { "bugs": "B01,B99" }"""
    })
    void aWrongRequestChangesNothing(String body) throws Exception {
        mockMvc.perform(put("/demo/bugs").header("X-Demo-Key", "test-only-key")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());

        assertThat(switches.allThatAreOn()).containsExactly(Bug.B04);
    }

    private static MockHttpServletRequestBuilder changeTo(String bugs) {
        return put("/demo/bugs").contentType(MediaType.APPLICATION_JSON).content("""
                { "bugs": "%s" }""".formatted(bugs));
    }
}
