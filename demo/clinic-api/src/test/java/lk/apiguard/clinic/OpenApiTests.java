package lk.apiguard.clinic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.oneOf;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.jayway.jsonpath.JsonPath;
import lk.apiguard.clinic.bug.BugSwitches;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.MockMvc;

/** APIGuard reads the OpenAPI file, so a mistake in it would hide endpoints from our tests. */
@SpringBootTest(properties = "springdoc.cache.disabled=true")
@AutoConfigureMockMvc
class OpenApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BugSwitches switches;

    @AfterEach
    void turnAllBugsOff() {
        switches.set("none");
    }

    /** B07 opens an endpoint, but the file must still say "login required". That difference is the bug. */
    @Test
    void theBugsNeverChangeTheFile() throws Exception {
        String withoutBugs = openApiFile();
        switches.set("all");

        // The cache is off in this test class. Otherwise we would compare the first file with itself.
        assertThat(openApiFile()).isEqualTo(withoutBugs);
    }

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
        assertThat(endpoints(true))
                .containsExactlyInAnyOrder("POST /auth/register", "POST /auth/login", "GET /doctors");
    }

    /** The file only describes the lock. This test tries the real one, also for every endpoint that we add later. */
    @Test
    void everyOtherEndpointIsReallyLocked() throws Exception {
        List<String> privateEndpoints = endpoints(false);
        assertThat(privateEndpoints).isNotEmpty();

        for (String endpoint : privateEndpoints) {
            assertThat(statusWithoutLogin(endpoint)).as("%s without a token", endpoint).isEqualTo(401);
        }
    }

    @Test
    void withAllBugsOnOnlyOnePrivateEndpointOpensWithoutLogin() throws Exception {
        switches.set("all");

        List<String> open = new ArrayList<>();
        for (String endpoint : endpoints(false)) {
            if (statusWithoutLogin(endpoint) != 401) {
                open.add(endpoint);
            }
        }
        assertThat(open).containsExactly("GET /family-members/{id}");
    }

    /** The logged-in user comes from the token, so it must not look like an input. */
    @Test
    void theOnlyInputsInAnAddressAreIds() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths..parameters[*].name", everyItem(is(oneOf("id", "patientId")))));
    }

    /** Without a real doctor as the example, APIGuard cannot create an appointment. */
    @Test
    void anAppointmentListsItsExampleDoctorAndLimits() throws Exception {
        String schema = "$.components.schemas.AppointmentRequest";

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath(schema + ".properties.doctorId.example").value(1))
                .andExpect(jsonPath(schema + ".required", containsInAnyOrder("doctorId", "date")))
                .andExpect(jsonPath(schema + ".properties.date.format").value("date"))
                .andExpect(jsonPath(schema + ".properties.note.maxLength").value(200))
                .andExpect(jsonPath("$.components.schemas.AppointmentResponse.required",
                        containsInAnyOrder("id", "ownerId", "doctorId", "date")))
                .andExpect(jsonPath("$.paths['/appointments'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/appointments/{id}'].delete.responses['204']").exists());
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
    void aFamilyMemberListsItsValuesAndLimits() throws Exception {
        String schema = "$.components.schemas.FamilyMemberRequest";

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath(schema + ".required", containsInAnyOrder("name", "relationship")))
                .andExpect(jsonPath(schema + ".properties.relationship.enum",
                        containsInAnyOrder("PARENT", "CHILD", "SPOUSE", "OTHER")))
                .andExpect(jsonPath(schema + ".properties.name.maxLength").value(100))
                .andExpect(jsonPath(schema + ".properties.birthYear.minimum").value(1900))
                .andExpect(jsonPath(schema + ".properties.birthYear.maximum").value(2026))
                .andExpect(jsonPath(schema + ".properties.note.maxLength").value(200))
                .andExpect(jsonPath("$.components.schemas.FamilyMemberResponse.required",
                        containsInAnyOrder("id", "ownerId", "name", "relationship")));
    }

    @Test
    void aReportListsItsLimits() throws Exception {
        String schema = "$.components.schemas.ReportRequest";

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath(schema + ".required", containsInAnyOrder("title", "content")))
                .andExpect(jsonPath(schema + ".properties.title.maxLength").value(100))
                .andExpect(jsonPath(schema + ".properties.content.maxLength").value(2000))
                .andExpect(jsonPath("$.components.schemas.ReportResponse.required",
                        containsInAnyOrder("id", "ownerId", "title", "content")));
    }

    /** 3 public and 16 private ones. A new endpoint must be added here on purpose. */
    @Test
    void theFileListsAllNineteenEndpoints() throws Exception {
        assertThat(endpoints(true)).hasSize(3);
        assertThat(endpoints(false)).hasSize(16);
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

    private int statusWithoutLogin(String endpoint) throws Exception {
        String[] parts = endpoint.split(" ");
        return mockMvc.perform(request(HttpMethod.valueOf(parts[0]), parts[1].replace("{id}", "1")))
                .andReturn().getResponse().getStatus();
    }

    private String openApiFile() throws Exception {
        return mockMvc.perform(get("/v3/api-docs")).andReturn().getResponse().getContentAsString();
    }

    /** All endpoints in the file, for example "GET /doctors". Public ones have an empty "security" list. */
    private List<String> endpoints(boolean isPublic) throws Exception {
        Map<String, Map<String, Map<String, Object>>> paths = JsonPath.read(openApiFile(), "$.paths");

        List<String> found = new ArrayList<>();
        paths.forEach((path, methods) -> methods.forEach((method, endpoint) -> {
            if (List.of().equals(endpoint.get("security")) == isPublic) {
                found.add(method.toUpperCase(Locale.ROOT) + " " + path);
            }
        }));
        return found;
    }
}
