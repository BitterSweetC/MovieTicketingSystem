package movies.entity.vo;

public record ServiceVO(String serviceId, String name, String description, boolean oncePerTicket) {
    @Override
    public String toString() {
        return name;
    }
}
