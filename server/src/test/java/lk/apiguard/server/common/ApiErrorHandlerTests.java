package lk.apiguard.server.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Uses a small controller that makes errors. It needs no database, so it is fast. */
@ExtendWith(OutputCaptureExtension.class)
class ApiErrorHandlerTests {

    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new BrokenController())
            .setControllerAdvice(new ApiErrorHandler())
            .addFilters(new RequestIdFilter())
            .build();

    @RestController
    static class BrokenController {

        record Input(@NotBlank String name, @Size(min = 10) String password) {
        }

        @PostMapping("/input")
        void input(@Valid @RequestBody Input input) {
        }

        @GetMapping("/not-found")
        void notFound() {
            throw new ApiException(ErrorCode.NOT_FOUND);
        }

        @GetMapping("/our-mistake")
        void ourMistake() {
            throw new IllegalStateException("private detail");
        }
    }

    @Test
    void aWrongFieldIsNamedButItsValueIsNeverRepeated(CapturedOutput log) throws Exception {
        String answer = mockMvc.perform(post("/input").contentType(MediaType.APPLICATION_JSON).content("""
                        { "name": "", "password": "Secret-9x" }"""))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.requestId", matchesPattern("[0-9a-f-]{36}")))
                .andExpect(content().json("""
                        {
                          "type": "about:blank",
                          "title": "Validation failed",
                          "status": 400,
                          "detail": "One or more fields are not valid.",
                          "code": "VALIDATION_FAILED",
                          "fieldErrors": [
                            { "field": "name", "message": "must not be blank" },
                            { "field": "password" }
                          ]
                        }""", JsonCompareMode.LENIENT))
                .andReturn().getResponse().getContentAsString();

        assertThat(answer).doesNotContain("Secret-9x");
        assertThat(log.getAll()).doesNotContain("Secret-9x");
    }

    @Test
    void brokenJsonIsNeverRepeated(CapturedOutput log) throws Exception {
        String answer = mockMvc.perform(post("/input").contentType(MediaType.APPLICATION_JSON).content("""
                        { "password": Secret-9x }"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist())
                .andReturn().getResponse().getContentAsString();

        assertThat(answer).doesNotContain("Secret");
        assertThat(log.getAll()).doesNotContain("Secret");
    }

    @Test
    void springErrorsHaveOurCodes() throws Exception {
        mockMvc.perform(get("/input"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", "POST"))
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
        mockMvc.perform(post("/input").contentType(MediaType.TEXT_PLAIN).content("hello"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
        mockMvc.perform(get("/no-such-page"))
                .andExpect(status().isNotFound());
    }

    /** Also for a browser that asks for HTML. */
    @Test
    void ourOwnErrorsUseTheirCode() throws Exception {
        mockMvc.perform(get("/not-found").accept(MediaType.TEXT_HTML))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void ourMistakeIsInTheLogButNotInTheAnswer(CapturedOutput log) throws Exception {
        String answer = mockMvc.perform(get("/our-mistake"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andReturn().getResponse().getContentAsString();

        assertThat(answer).doesNotContain("private detail").doesNotContain("Exception");
        assertThat(log.getAll()).contains("private detail");
    }
}
