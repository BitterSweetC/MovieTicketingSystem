package movies.entity.vo;

public final class ServiceVO {
    private final String serviceId;
    private final String name;
    private final String description;
    private final boolean oncePerTicket;

    public ServiceVO(String serviceId,
        String name,
        String description,
        boolean oncePerTicket) {
        this.serviceId = serviceId;
        this.name = name;
        this.description = description;
        this.oncePerTicket = oncePerTicket;
    }

    public String serviceId() {
        return serviceId;
    }

    public String name() {
        return name;
    }

    public String description() {
        return description;
    }

    public boolean oncePerTicket() {
        return oncePerTicket;
    }

    @Override
    public String toString() {
        return name;
    }
}
