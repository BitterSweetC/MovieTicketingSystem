package movies.entity.vo;

public final class CustomerVO {
    private final String customerId;
    private final String name;
    private final int level;

    public CustomerVO(String customerId,
        String name,
        int level) {
        this.customerId = customerId;
        this.name = name;
        this.level = level;
    }

    public String customerId() {
        return customerId;
    }

    public String name() {
        return name;
    }

    public int level() {
        return level;
    }
}
