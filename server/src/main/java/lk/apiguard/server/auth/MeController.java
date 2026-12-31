package lk.apiguard.server.auth;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Contract endpoint 3. */
@RestController
public class MeController {

    private final AccountService accountService;

    public MeController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/api/v1/me")
    public UserResponse me(@AuthenticationPrincipal Jwt token) {
        return accountService.get(CurrentUser.idOf(token));
    }
}
