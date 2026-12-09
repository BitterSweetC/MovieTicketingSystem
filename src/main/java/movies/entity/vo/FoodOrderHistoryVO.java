package movies.entity.vo;

import movies.entity.Money;

public final class FoodOrderHistoryVO {
    private final String items;
    private final Money total;
    private final Money preferredDiscount;
    private final String fulfillment;
    private final String paymentReference;
    private final String refundReference;

    public FoodOrderHistoryVO(String items, Money total, String fulfillment, String paymentReference,
                              Money preferredDiscount) {
        this(items, total, fulfillment, paymentReference, preferredDiscount, null);
    }

    // refundReference is null until the booking is cancelled and the food is refunded.
    public FoodOrderHistoryVO(String items, Money total, String fulfillment, String paymentReference,
                              Money preferredDiscount, String refundReference) {
        this.items = items;
        this.total = total;
        this.preferredDiscount = preferredDiscount;
        this.fulfillment = fulfillment;
        this.paymentReference = paymentReference;
        this.refundReference = refundReference;
    }

    public String items() {
        return items;
    }

    public Money total() {
        return total;
    }

    public Money preferredDiscount() {
        return preferredDiscount;
    }

    public String fulfillment() {
        return fulfillment;
    }

    public String paymentReference() {
        return paymentReference;
    }

    public String refundReference() {
        return refundReference;
    }

    public boolean isRefunded() {
        return refundReference != null;
    }
}
