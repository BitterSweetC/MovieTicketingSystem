package movies.entity.dto;

/**
 * Sent by the checkout dialog (and the upgrade dialog): who pays, for which booking, and how.
 * paymentMethod is "CARD" or "CASH"; "DECLINE" simulates a declined card for the demo.
 * bookingId is empty when the payment is not for a booking (the Preferred upgrade).
 */
public class PaymentDTO {
    private String customerId;
    private String bookingId;
    private String paymentMethod;

    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public String getBookingId() { return bookingId; }
    public void setBookingId(String bookingId) { this.bookingId = bookingId; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
}
