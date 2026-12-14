package movies.entity.vo;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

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
        history.forEach(Objects::requireNonNull);
        this.history = Collections.unmodifiableList(new ArrayList<>(history));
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
