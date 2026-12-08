package movies.service.impl;

import movies.entity.Money;
import movies.exception.PaymentException;
import movies.service.PaymentService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// The simulated payment service.
class MockPaymentServiceImplTest {

    private final PaymentService payments = new MockPaymentServiceImpl();

    @Test
    void aPaymentReturnsANewReferenceEachTime() {
        String first = payments.pay(Money.of("34.00"), "CARD");
        String second = payments.pay(Money.of("34.00"), "CASH");
        assertTrue(first.matches("PAY-[0-9A-F]{12}"), first);
        assertNotEquals(first, second);
    }

    @Test
    void theDeclineMethodIsAlwaysDeclined() {
        assertThrows(PaymentException.class, () -> payments.pay(Money.of("10.00"), "DECLINE"));
        assertThrows(PaymentException.class, () -> payments.pay(Money.of("10.00"), "decline"));
    }

    @Test
    void aPaymentNeedsAMethodAndAValidAmount() {
        assertThrows(PaymentException.class, () -> payments.pay(Money.of("10.00"), " "));
        assertThrows(PaymentException.class, () -> payments.pay(Money.of("-1.00"), "CARD"));
        assertThrows(PaymentException.class, () -> payments.pay(null, "CARD"));
    }

    @Test
    void aRefundNeedsTheEarlierPayment() {
        assertTrue(payments.refund("PAY-0123456789AB", Money.of("34.00")).matches("RF-[0-9A-F]{12}"));
        assertThrows(PaymentException.class, () -> payments.refund("", Money.of("34.00")));
    }
}
