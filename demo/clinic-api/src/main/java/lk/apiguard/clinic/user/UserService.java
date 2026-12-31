package lk.apiguard.clinic.user;

import java.util.List;

import lk.apiguard.clinic.bug.Bug;
import lk.apiguard.clinic.bug.BugSwitches;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final BugSwitches bugs;

    public UserService(UserRepository userRepository, BugSwitches bugs) {
        this.userRepository = userRepository;
        this.bugs = bugs;
    }

    public List<UserResponse> listAllForAdmin(Long currentUserId) {
        if (!bugs.isOn(Bug.B10)) {
            checkIsAdmin(currentUserId);
        }
        return userRepository.findAll(Sort.by("id")).stream()
                .map(UserResponse::from)
                .toList();
    }

    /** Asks the database and not the token, so a changed role works at once. */
    private void checkIsAdmin(Long userId) {
        boolean isAdmin = userRepository.findById(userId)
                .filter(user -> user.getRole() == Role.ADMIN)
                .isPresent();
        if (!isAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only an admin can see this.");
        }
    }
}
