package lk.apiguard.server.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.time.Instant;

import lk.apiguard.server.ServerTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

@ServerTest
class AppUserRepositoryTests {

    private static final Instant NOW = Instant.parse("2027-01-15T08:30:00Z");

    @Autowired
    private AppUserRepository appUserRepository;

    @Test
    void savesAndFindsAUser() {
        AppUser saved = appUserRepository.save(new AppUser("saved@example.com", "some-hash", NOW));

        assertThat(appUserRepository.findByEmail("saved@example.com")).get()
                .usingRecursiveComparison().isEqualTo(saved);
        assertThat(saved.getId()).isNotNull();
    }

    /** The last protection against two accounts with one email. */
    @Test
    void theDatabaseRefusesTheSameEmailTwice() {
        appUserRepository.save(new AppUser("twice@example.com", "some-hash", NOW));

        assertThatExceptionOfType(DataIntegrityViolationException.class)
                .isThrownBy(() -> appUserRepository.save(new AppUser("twice@example.com", "other-hash", NOW)));
    }
}
