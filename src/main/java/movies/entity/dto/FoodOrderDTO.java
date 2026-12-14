package movies.entity.dto;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class FoodOrderDTO {
    private final String customerId;
    private final String ticketId;
    private final String providerId;
    private final Map<String, Integer> quantities;
    private final boolean seatDelivery;
    private final String paymentMethod;

    public FoodOrderDTO(String customerId, String ticketId, String providerId, Map<String, Integer> quantities, boolean seatDelivery, String paymentMethod) {
        this.customerId = customerId;
        this.ticketId = ticketId;
        this.providerId = providerId;
        Map<String, Integer> copy = new LinkedHashMap<>(quantities);
        if (copy.containsKey(null) || copy.containsValue(null)) {
            throw new NullPointerException("Menu items and quantities cannot be null");
        }
        this.quantities = Collections.unmodifiableMap(copy);
        this.seatDelivery = seatDelivery;
        this.paymentMethod = paymentMethod;
    }

    public String customerId() {
        return customerId;
    }

    public String ticketId() {
        return ticketId;
    }

    public String providerId() {
        return providerId;
    }

    public Map<String, Integer> quantities() {
        return quantities;
    }

    public boolean seatDelivery() {
        return seatDelivery;
    }

    public String paymentMethod() {
        return paymentMethod;
    }

}
