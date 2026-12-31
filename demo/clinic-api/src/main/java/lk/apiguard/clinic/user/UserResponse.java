package lk.apiguard.clinic.user;

/** The JSON that we send. It has no password and no hash. */
public record UserResponse(Long id, String email, String name, Role role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getName(), user.getRole());
    }
}
