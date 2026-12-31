package lk.apiguard.clinic.bug;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Turns bugs on and off without a restart, for the live demo. It is not in the OpenAPI file. */
@Hidden
@RestController
public class DemoController {

    private final BugSwitches switches;
    private final String demoKey;

    public DemoController(BugSwitches switches, @Value("${clinic.demo-key}") String demoKey) {
        this.switches = switches;
        this.demoKey = demoKey;
    }

    record BugsRequest(String bugs) {
    }

    record BugsResponse(List<Bug> on) {
    }

    @PutMapping("/demo/bugs")
    BugsResponse changeBugs(@RequestHeader(name = "X-Demo-Key", required = false) String key,
            @RequestBody BugsRequest request) {
        checkKey(key);
        if (request.bugs() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The field \"bugs\" is missing.");
        }
        try {
            switches.set(request.bugs());
        } catch (IllegalArgumentException wrongName) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, wrongName.getMessage());
        }
        return new BugsResponse(switches.allThatAreOn());
    }

    private void checkKey(String key) {
        // First: without this, an empty key in the request would match an empty setting.
        if (demoKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        // isEqual always takes the same time, so nobody can guess the key letter by letter.
        if (key == null || !MessageDigest.isEqual(bytes(key), bytes(demoKey))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }
}
