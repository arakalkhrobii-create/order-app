package com.example.order;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Unit tests for OrderService. Student: 202310877 */
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    private static final double DELTA = 0.0001;

    @Mock
    private PaymentGateway gateway;

    private OrderService service;

    @BeforeEach
    void setUp() {
        service = new OrderService(gateway);
    }

    // ---------- happy path ----------

    @Test
    void successfulCheckout_returnsPaidAndCorrectTotal() {
        when(gateway.charge("C-1", 60.0)).thenReturn(true);

        Order order = service.checkout("C-1", 2, 30.0);

        assertEquals("PAID", order.getStatus());
        assertEquals(60.0, order.getTotal(), DELTA);
        assertEquals("C-1", order.getCustomerId());
        verify(gateway).charge("C-1", 60.0);
        assertTrue(service.findById(order.getId()).isPresent());
    }

    @Test
    void declinedPayment_returnsFailed() {
        when(gateway.charge(anyString(), anyDouble())).thenReturn(false);

        Order order = service.checkout("C-1", 2, 30.0);

        assertEquals("FAILED", order.getStatus());
        verify(gateway).charge("C-1", 60.0);
    }

    // ---------- validation: gateway must never be called ----------

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void missingCustomerId_isRejected(String customerId) {
        assertThrows(IllegalArgumentException.class,
                () -> service.checkout(customerId, 1, 10.0));
        verifyNoInteractions(gateway);
    }

    @Test
    void quantityZero_isRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> service.checkout("C-1", 0, 10.0));
        verifyNoInteractions(gateway);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, -5, -100})
    void negativeQuantity_isRejected(int quantity) {
        assertThrows(IllegalArgumentException.class,
                () -> service.checkout("C-1", quantity, 10.0));
        verifyNoInteractions(gateway);
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -0.01, -10.0})
    void unitPriceZeroOrNegative_isRejected(double price) {
        assertThrows(IllegalArgumentException.class,
                () -> service.checkout("C-1", 1, price));
        verifyNoInteractions(gateway);
    }

    // ---------- discount rule: 10% only when subtotal > 100 ----------

    @Test
    void subtotalBelowThreshold_hasNoDiscount() {
        when(gateway.charge(anyString(), anyDouble())).thenReturn(true);

        Order order = service.checkout("C-1", 3, 30.0); // subtotal 90

        assertEquals(90.0, order.getTotal(), DELTA);
        verify(gateway).charge("C-1", 90.0);
    }

    @Test
    void subtotalExactly100_hasNoDiscount() {
        when(gateway.charge(anyString(), anyDouble())).thenReturn(true);

        Order order = service.checkout("C-1", 4, 25.0); // subtotal exactly 100

        assertEquals(100.0, order.getTotal(), DELTA);
        verify(gateway).charge("C-1", 100.0);
    }

    @Test
    void subtotalJustAbove100_getsTenPercentDiscount() {
        when(gateway.charge(anyString(), anyDouble())).thenReturn(true);

        Order order = service.checkout("C-1", 1, 100.01); // subtotal just above 100

        assertEquals(90.009, order.getTotal(), DELTA);
        ArgumentCaptor<Double> charged = ArgumentCaptor.forClass(Double.class);
        verify(gateway).charge(eq("C-1"), charged.capture());
        assertEquals(90.009, charged.getValue(), DELTA);
    }

    @Test
    void largeSubtotal_getsTenPercentDiscount() {
        when(gateway.charge(anyString(), anyDouble())).thenReturn(true);

        Order order = service.checkout("C-1", 5, 30.0); // subtotal 150 -> 135

        assertEquals(135.0, order.getTotal(), DELTA);
        verify(gateway).charge("C-1", 135.0);
    }

    // ---------- lookup ----------

    @Test
    void findById_unknownId_isEmpty() {
        assertTrue(service.findById("does-not-exist").isEmpty());
        verifyNoInteractions(gateway);
    }
}
