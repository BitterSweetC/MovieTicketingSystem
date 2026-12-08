package movies.entity.dto;

public final class LoginDTO {
    private final String usernameOrEmail;
    private final char[] password;

    public LoginDTO(String usernameOrEmail,
        char[] password) {
        this.usernameOrEmail = usernameOrEmail;
        this.password = password;
    }

    public String usernameOrEmail() {
        return usernameOrEmail;
    }

    public char[] password() {
        return password;
    }
}
