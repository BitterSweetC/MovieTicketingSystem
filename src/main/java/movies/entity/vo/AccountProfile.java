package movies.entity.vo;

import movies.util.Copies;
import java.time.LocalDateTime;
import java.util.List;

public final class AccountProfile {
    private final CustomerVO customer;
    private final String email;
    private final String username;
    private final LocalDateTime joinedAt;
    private final List<String> history;

    public AccountProfile(CustomerVO customer, String email, String username, LocalDateTime joinedAt, List<String> history) {
        this.customer = customer;
        this.email = email;
        this.username = username;
        this.joinedAt = joinedAt;
        this.history = Copies.list(history);
    }

    public CustomerVO customer() {
        return customer;
    }

    public String email() {
        return email;
    }

    public String username() {
        return username;
    }

    public LocalDateTime joinedAt() {
        return joinedAt;
    }

    public List<String> history() {
        return history;
    }
}
