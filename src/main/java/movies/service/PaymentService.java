package movies.service;

import movies.entity.Money;

/**
 * Takes and gives back money. Everything that charges the customer (tickets, the Preferred upgrade,
 * food) goes through this interface, so the simulated payment can be swapped for a real one, or for
 * one that always fails in a test, without changing the code that calls it.
 */
public interface PaymentService {

    /**
     * Charges the amount with the chosen payment method (for example "CARD" or "CASH") and returns
     * the payment reference. Throws movies.exception.PaymentException if the payment is declined.
     */
    String pay(Money amount, String paymentMethod);

    /**
     * Gives back an amount of an earlier payment and returns the refund reference.
     * Throws movies.exception.PaymentException if the refund fails.
     */
    String refund(String paymentReference, Money amount);
}
