package movies.entity.vo;

public final class FoodProviderVO {
    private final String providerId;
    private final String name;
    private final String fulfillmentType;
    private final String location;

    public FoodProviderVO(String providerId,
        String name,
        String fulfillmentType,
        String location) {
        this.providerId = providerId;
        this.name = name;
        this.fulfillmentType = fulfillmentType;
        this.location = location;
    }

    public String providerId() {
        return providerId;
    }

    public String name() {
        return name;
    }

    public String fulfillmentType() {
        return fulfillmentType;
    }

    public String location() {
        return location;
    }

    @Override
    public String toString() {
        return name;
    }
}
