package movies.entity.vo;

public record FoodProviderVO(String providerId, String name, String fulfillmentType, String location) {
    @Override
    public String toString() {
        return name;
    }
}
