package lk.apiguard.clinic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import lk.apiguard.clinic.user.Role;
import lk.apiguard.clinic.user.User;
import lk.apiguard.clinic.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class SeedDataTests {

    @Autowired
    private UserRepository userRepository;

    @Test
    void theThreeSeedUsersAlwaysHaveTheSameIds() {
        assertThat(userRepository.findAll())
                .extracting(User::getId, User::getEmail, User::getRole)
                .contains(
                        tuple(1L, "admin@example.com", Role.ADMIN),
                        tuple(2L, "patient.a@example.com", Role.PATIENT),
                        tuple(3L, "patient.b@example.com", Role.PATIENT));
    }
}
