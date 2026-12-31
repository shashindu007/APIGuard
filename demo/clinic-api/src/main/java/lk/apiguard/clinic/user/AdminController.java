package lk.apiguard.clinic.user;

import java.util.List;

import lk.apiguard.clinic.auth.CurrentUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AdminController {

    private final UserService userService;

    public AdminController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/admin/users")
    public List<UserResponse> listUsers(@AuthenticationPrincipal Jwt token) {
        return userService.listAllForAdmin(CurrentUser.idOf(token));
    }
}
