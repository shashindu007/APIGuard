package lk.apiguard.clinic.bug;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Unit tests: they need only this one class, so Spring does not start. */
class BugSwitchesTests {

    @ParameterizedTest
    @ValueSource(strings = {"none", "NONE", "", " "})
    void noneMeansNoBugs(String text) {
        assertThat(bugsOn(new BugSwitches(text))).isEmpty();
    }

    @Test
    void allMeansEveryBug() {
        assertThat(bugsOn(new BugSwitches("all"))).containsExactly(Bug.values());
    }

    @ParameterizedTest
    @ValueSource(strings = {"B01,B03", " b03 , b01 "})
    void aListTurnsOnOnlyItsBugs(String text) {
        assertThat(bugsOn(new BugSwitches(text))).containsExactly(Bug.B01, Bug.B03);
    }

    /** If a wrong name were ignored, we would think that a bug is on when it is not. */
    @ParameterizedTest
    @ValueSource(strings = {"B1", "B99", "B01,", ",", "B01;B03", "none,B01"})
    void aWrongNameIsRefusedAndChangesNothing(String text) {
        BugSwitches switches = new BugSwitches("B01");

        assertThatIllegalArgumentException().isThrownBy(() -> switches.set(text))
                .withMessage("The bugs must be none, all, or a list such as B01,B04.");
        assertThat(bugsOn(switches)).containsExactly(Bug.B01);
    }

    private static List<Bug> bugsOn(BugSwitches switches) {
        return Arrays.stream(Bug.values()).filter(switches::isOn).toList();
    }
}
