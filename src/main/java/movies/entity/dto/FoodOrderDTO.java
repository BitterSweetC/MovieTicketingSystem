package movies.entity.dto;

import java.util.Map;

public record FoodOrderDTO(String customerId, String ticketId, String providerId,
                           Map<String, Integer> quantities, boolean seatDelivery,
                           String paymentMethod) {
    public FoodOrderDTO {
        quantities = Map.copyOf(quantities);
    }
}
