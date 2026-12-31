package lk.apiguard.clinic.bug;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "clinic.demo-key=")
@AutoConfigureMockMvc
class DemoBugsWithoutKeyTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BugSwitches switches;

    /** An empty key in the request is not the right key when no key is set. */
    @ParameterizedTest
    @ValueSource(strings = {"", "some-key"})
    void withoutAKeyInTheSettingsTheEndpointDoesNotExist(String key) throws Exception {
        mockMvc.perform(put("/demo/bugs").header("X-Demo-Key", key)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                { "bugs": "all" }"""))
                .andExpect(status().isNotFound());

        assertThat(switches.allThatAreOn()).isEmpty();
    }
}
