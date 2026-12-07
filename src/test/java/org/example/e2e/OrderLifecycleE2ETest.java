package org.example.e2e;

import org.example.Constants;
import org.example.web.dto.RepairOrderResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class OrderLifecycleE2ETest extends AbstractE2ETest {
    @Test
    void fullLifecycle_shouldApplyTenPercentDiscountAboveThreshold() {
        RepairOrderResponse completed = api.completedOrder(
                new BigDecimal("6000.00"), new BigDecimal("6000.00"), 300);

        assertEquals("COMPLETED", completed.status().name());
        assertNotNull(completed.completedAt());
        assertEquals(0, new BigDecimal("10800.00").compareTo(completed.commercialPrice()));
    }

    @Test
    void smallOrder_shouldUseMinimumCost() {
        RepairOrderResponse completed = api.completedOrder(
                new BigDecimal("45.50"), BigDecimal.ZERO, 30);

        assertEquals(0, Constants.MIN_COST.compareTo(completed.commercialPrice()));
    }
}
