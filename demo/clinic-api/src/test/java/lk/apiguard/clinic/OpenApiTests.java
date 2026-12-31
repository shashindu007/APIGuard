package lk.apiguard.clinic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.jayway.jsonpath.JsonPath;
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
    void loginIsRequiredByDefault() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.info.title").value("Clinic API"))
                .andExpect(jsonPath("$.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }

    /** An empty "security" list means: no login. APIGuard does not test these endpoints. */
    @Test
    void onlyTheseThreeEndpointsArePublic() throws Exception {
        String file = mockMvc.perform(get("/v3/api-docs")).andReturn().getResponse().getContentAsString();
        Map<String, Map<String, Map<String, Object>>> paths = JsonPath.read(file, "$.paths");

        List<String> publicEndpoints = new ArrayList<>();
        paths.forEach((path, methods) -> methods.forEach((method, endpoint) -> {
            if (List.of().equals(endpoint.get("security"))) {
                publicEndpoints.add(method + " " + path);
            }
        }));

        assertThat(publicEndpoints)
                .containsExactlyInAnyOrder("post /auth/register", "post /auth/login", "get /doctors");
    }

    /** APIGuard makes its test data from these rules. */
    @Test
    void registerListsItsRequiredFieldsAndLimits() throws Exception {
        String schema = "$.components.schemas.RegisterRequest";

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['/auth/register'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/auth/register'].post.responses['200']").doesNotExist())
                .andExpect(jsonPath(schema + ".required", containsInAnyOrder("email", "password", "name")))
                .andExpect(jsonPath(schema + ".properties.email.format").value("email"))
                .andExpect(jsonPath(schema + ".properties.password.minLength").value(10))
                .andExpect(jsonPath(schema + ".properties.password.maxLength").value(72))
                .andExpect(jsonPath(schema + ".properties.name.maxLength").value(100));
    }

    @Test
    void answersListTheFieldsThatAreAlwaysThere() throws Exception {
        String schemas = "$.components.schemas.";

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath(schemas + "DoctorResponse.required", containsInAnyOrder("id", "name", "speciality")))
                .andExpect(jsonPath(schemas + "UserResponse.required", containsInAnyOrder("id", "email", "name", "role")))
                .andExpect(jsonPath(schemas + "LoginResponse.required", containsInAnyOrder("token")));
    }

    /** APIGuard refuses a file with passwords or tokens in it, so ours must be clean. */
    @Test
    void passwordsAndTokensHaveNoExample() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$..password.type").isNotEmpty())
                .andExpect(jsonPath("$..token.type").isNotEmpty())
                .andExpect(jsonPath("$..password.example").isEmpty())
                .andExpect(jsonPath("$..token.example").isEmpty());
    }

    @Test
    void swaggerPageOpens() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"swagger-ui\"")));
    }
}
