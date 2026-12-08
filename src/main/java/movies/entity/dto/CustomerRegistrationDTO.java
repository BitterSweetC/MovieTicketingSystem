package movies.entity.dto;

public final class CustomerRegistrationDTO {
    private final String name;
    private final String email;
    private final String username;
    private final char[] password;

    public CustomerRegistrationDTO(String name,
        String email,
        String username,
        char[] password) {
        this.name = name;
        this.email = email;
        this.username = username;
        this.password = password;
    }

    public String name() {
        return name;
    }

    public String email() {
        return email;
    }

    public String username() {
        return username;
    }

    public char[] password() {
        return password;
    }
}
