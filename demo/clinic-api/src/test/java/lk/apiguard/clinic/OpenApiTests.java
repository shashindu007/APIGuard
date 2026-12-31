package lk.apiguard.clinic;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/** APIGuard reads the OpenAPI file, so a mistake in it would hide endpoints from our tests. */
@SpringBootTest
@AutoConfigureMockMvc
class OpenApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void openApiFileDescribesTheDoctorsEndpoint() throws Exception {
        String doctors = "$.paths['/doctors'].get";

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi", startsWith("3.1")))
                .andExpect(jsonPath(doctors + ".operationId").value("listDoctors"))
                .andExpect(jsonPath(doctors + ".responses['200'].content['application/json'].schema.type")
                        .value("array"));
    }

    @Test
    void swaggerPageOpens() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"swagger-ui\"")));
    }
}
