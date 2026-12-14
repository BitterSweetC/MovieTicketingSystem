package movies.service.impl;

import movies.entity.Money;
import movies.exception.PaymentException;
import movies.service.PaymentService;

import java.util.Locale;
import java.util.UUID;

/**
 * A simulated payment service: no bank is contacted. Every payment succeeds except the method
 * "DECLINE", so a declined payment can be shown in the demo. References look like the sample data:
 * "PAY-" or "RF-" followed by 12 characters.
 */
public class MockPaymentServiceImpl implements PaymentService {

    // The payment method that is always declined, for the demo.
    public static final String DECLINE = "DECLINE";

    @Override
    public String pay(Money amount, String paymentMethod) {
        checkAmount(amount);
        if (paymentMethod == null || paymentMethod.trim().isEmpty()) {
            throw new PaymentException("Please choose a payment method.");
        }
        if (paymentMethod.trim().equalsIgnoreCase(DECLINE)) {
            throw new PaymentException("The payment was declined by the bank.");
        }
        return "PAY-" + randomCode();
    }

    @Override
    public String refund(String paymentReference, Money amount) {
        checkAmount(amount);
        if (paymentReference == null || paymentReference.trim().isEmpty()) {
            throw new PaymentException("There is no payment to refund.");
        }
        return "RF-" + randomCode();
    }

    // Refuses a missing or negative amount. Zero is allowed (a free show).
    private static void checkAmount(Money amount) {
        if (amount == null || amount.isNegative()) {
            throw new PaymentException("The amount to pay is not valid.");
        }
    }

    // 12 random upper-case hex characters.
    private static String randomCode() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT);
    }
}
