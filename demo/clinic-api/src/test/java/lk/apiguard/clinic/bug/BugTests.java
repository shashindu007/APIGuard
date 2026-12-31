package lk.apiguard.clinic.bug;

import static lk.apiguard.clinic.TestUsers.patientA;
import static lk.apiguard.clinic.TestUsers.patientB;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.util.ArrayList;
import java.util.List;

import com.jayway.jsonpath.JsonPath;
import lk.apiguard.clinic.familymember.FamilyMemberService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.server.ResponseStatusException;

/** Integration tests: patient B really attacks patient A's records, with the bugs on and off. */
@SpringBootTest
@AutoConfigureMockMvc
class BugTests {

    /** Written into A's records. If B sees it, B has seen A's data. */
    private static final String MARKER_OF_A = "marker-of-A";
    private static final String CHANGE_OF_B = "changed-by-B";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BugSwitches switches;

    @Autowired
    private FamilyMemberService familyMemberService;

    /** Other test classes use the same running app, and they expect the safe API. */
    @AfterEach
    void turnAllBugsOff() {
        switches.set("none");
    }

    /** Tries every attack and not only one, so a switch that also opens another endpoint is found. */
    @ParameterizedTest
    @EnumSource
    void onlyTheAttackOfTheBugThatIsOnWorks(Bug bug) throws Exception {
        switches.set(bug.name());
        assertThat(attacksThatWork()).containsExactly(bug);

        switches.set("none");
        assertThat(attacksThatWork()).isEmpty();
    }

    @Test
    void allBugsWorkTogether() throws Exception {
        switches.set("all");

        assertThat(attacksThatWork()).hasSize(10).containsExactly(Bug.values());
    }

    /** Later, a hole that is not in our list of bugs would look like a false alarm of APIGuard. */
    @Test
    void theEndpointsWithoutABugStaySafeWithAllBugsOn() throws Exception {
        switches.set("all");
        newAppointment();
        String member = newFamilyMember();

        assertThat(asB(get("/appointments")).getContentAsString()).doesNotContain(MARKER_OF_A);
        assertThat(asB(get("/family-members")).getContentAsString()).doesNotContain(MARKER_OF_A);
        assertThat(asB(delete(member)).getStatus()).isEqualTo(404);
        assertThat(asA(get(member)).getStatus()).isEqualTo(200);
    }

    /** The status says "refused", but the data has changed. A tool that trusts the status misses this bug. */
    @Test
    void b08Answers403ButSavesTheChange() throws Exception {
        switches.set("B08");
        String member = newFamilyMember();

        MockHttpServletResponse answer = asB(put(member), familyMemberWithNote(CHANGE_OF_B));

        assertThat(answer.getStatus()).isEqualTo(403);
        assertThat(asA(get(member)).getContentAsString()).contains(CHANGE_OF_B);
        // A can still change A's own record.
        assertThat(asA(put(member), familyMemberWithNote("changed-by-A")).getStatus()).isEqualTo(200);
    }

    /** B07 can be turned off while a request without a user is on its way. */
    @Test
    void aRequestWithoutAUserFindsNothingWhenB07IsOff() throws Exception {
        long id = Long.parseLong(newFamilyMember().replace("/family-members/", ""));

        assertThatExceptionOfType(ResponseStatusException.class)
                .isThrownBy(() -> familyMemberService.get(null, id))
                .matches(error -> error.getStatusCode().value() == 404);
    }

    private List<Bug> attacksThatWork() throws Exception {
        List<Bug> working = new ArrayList<>();
        for (Bug bug : Bug.values()) {
            if (attackWorks(bug)) {
                working.add(bug);
            }
        }
        return working;
    }

    /** Every attack uses a new record of A. For a change or a delete, A reads the record again as proof. */
    private boolean attackWorks(Bug bug) throws Exception {
        return switch (bug) {
            case B01 -> showsDataOfA(asB(get(newAppointment())));
            case B02 -> {
                String appointment = newAppointment();
                asB(put(appointment), appointmentWithNote(CHANGE_OF_B));
                yield asA(get(appointment)).getContentAsString().contains(CHANGE_OF_B);
            }
            case B03 -> isGoneAfterBDeletes(newAppointment());
            case B04 -> showsDataOfA(asB(get(newReport())));
            case B05 -> isGoneAfterBDeletes(newReport());
            case B06 -> {
                newReport();
                yield showsDataOfA(asB(get("/reports")));
            }
            case B07 -> showsDataOfA(withoutLogin(get(newFamilyMember())));
            case B08 -> {
                String member = newFamilyMember();
                asB(put(member), familyMemberWithNote(CHANGE_OF_B));
                yield asA(get(member)).getContentAsString().contains(CHANGE_OF_B);
            }
            case B09 -> {
                newAppointment();
                yield showsDataOfA(asB(get("/appointments/search?patientId=2")));
            }
            case B10 -> asB(get("/admin/users")).getContentAsString().contains("patient.a@example.com");
        };
    }

    private boolean isGoneAfterBDeletes(String address) throws Exception {
        asB(delete(address));
        return asA(get(address)).getStatus() == 404;
    }

    private static boolean showsDataOfA(MockHttpServletResponse answer) throws Exception {
        return answer.getStatus() == 200 && answer.getContentAsString().contains(MARKER_OF_A);
    }

    private String newAppointment() throws Exception {
        return createAsA("/appointments", appointmentWithNote(MARKER_OF_A));
    }

    private String newReport() throws Exception {
        return createAsA("/reports", """
                { "title": "Blood test", "content": "%s" }""".formatted(MARKER_OF_A));
    }

    private String newFamilyMember() throws Exception {
        return createAsA("/family-members", familyMemberWithNote(MARKER_OF_A));
    }

    private static String familyMemberWithNote(String note) {
        return """
                { "name": "Kasun", "relationship": "CHILD", "note": "%s" }""".formatted(note);
    }

    private static String appointmentWithNote(String note) {
        return """
                { "doctorId": 1, "date": "2027-02-01", "note": "%s" }""".formatted(note);
    }

    /** Returns the address of the new record, for example "/appointments/5". */
    private String createAsA(String path, String body) throws Exception {
        MockHttpServletResponse answer = send(post(path).contentType(MediaType.APPLICATION_JSON).content(body), patientA());
        assertThat(answer.getStatus()).isEqualTo(201);
        return path + "/" + JsonPath.read(answer.getContentAsString(), "$.id");
    }

    private MockHttpServletResponse asA(MockHttpServletRequestBuilder request) throws Exception {
        return send(request, patientA());
    }

    private MockHttpServletResponse asA(MockHttpServletRequestBuilder request, String body) throws Exception {
        return send(request.contentType(MediaType.APPLICATION_JSON).content(body), patientA());
    }

    private MockHttpServletResponse withoutLogin(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request).andReturn().getResponse();
    }

    private MockHttpServletResponse asB(MockHttpServletRequestBuilder request) throws Exception {
        return send(request, patientB());
    }

    private MockHttpServletResponse asB(MockHttpServletRequestBuilder request, String body) throws Exception {
        return send(request.contentType(MediaType.APPLICATION_JSON).content(body), patientB());
    }

    private MockHttpServletResponse send(MockHttpServletRequestBuilder request, RequestPostProcessor user)
            throws Exception {
        return mockMvc.perform(request.with(user)).andReturn().getResponse();
    }
}
