package lk.apiguard.clinic.bug;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Knows which bugs are on. With "none", the API is safe. */
@Component
public class BugSwitches {

    private static final Logger log = LoggerFactory.getLogger(BugSwitches.class);

    private static final String ALLOWED = "The bugs must be none, all, or a list such as B01,B04.";

    /** Many requests read this at the same time. "volatile" shows a change to all of them at once. */
    private volatile Set<Bug> on;

    public BugSwitches(@Value("${clinic.bugs}") String bugs) {
        set(bugs);
    }

    public boolean isOn(Bug bug) {
        return on.contains(bug);
    }

    public List<Bug> allThatAreOn() {
        return List.copyOf(on);
    }

    /** With a wrong name, this throws an exception and nothing changes. */
    public final void set(String bugs) {
        on = parse(bugs);
        if (!on.isEmpty()) {
            log.warn("This API is unsafe on purpose. Bugs that are on: {}", on);
        }
    }

    private static Set<Bug> parse(String bugs) {
        String text = bugs.strip().toUpperCase(Locale.ROOT);
        if (text.isEmpty() || text.equals("NONE")) {
            return Set.of();
        }
        if (text.equals("ALL")) {
            return EnumSet.allOf(Bug.class);
        }
        Set<Bug> found = EnumSet.noneOf(Bug.class);
        // -1 keeps empty parts, so "B01," is refused and not guessed.
        for (String name : text.split(",", -1)) {
            try {
                found.add(Bug.valueOf(name.strip()));
            } catch (IllegalArgumentException unknownName) {
                throw new IllegalArgumentException(ALLOWED);
            }
        }
        return found;
    }
}
