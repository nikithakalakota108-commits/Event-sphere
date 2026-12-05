package com.eventsphere;

import com.eventsphere.validation.ValidationUtil;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class ValidationUtilTest {

    @Test
    void validatesEmailAndPhone() {
        assertDoesNotThrow(() -> ValidationUtil.validateEmail("organizer@eventsphere.local"));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtil.validateEmail("bad-email"));

        assertDoesNotThrow(() -> ValidationUtil.validatePhone("+1-555-0142"));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtil.validatePhone("12"));
    }

    @Test
    void validatesScheduleWindowsAndOverlaps() {
        LocalDate d1 = LocalDate.of(2026, 5, 10);
        LocalDate d2 = LocalDate.of(2026, 5, 11);

        assertDoesNotThrow(() -> ValidationUtil.validateScheduleWindow(
                d1, d1, LocalTime.of(9, 0), LocalTime.of(17, 0)));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtil.validateScheduleWindow(
                d2, d1, LocalTime.of(9, 0), LocalTime.of(17, 0)));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtil.validateScheduleWindow(
                d1, d1, LocalTime.of(17, 0), LocalTime.of(9, 0)));

        LocalDateTime aStart = LocalDateTime.of(d1, LocalTime.of(9, 0));
        LocalDateTime aEnd = LocalDateTime.of(d1, LocalTime.of(12, 0));
        LocalDateTime bTouch = LocalDateTime.of(d1, LocalTime.of(12, 0));
        LocalDateTime bTouchEnd = LocalDateTime.of(d1, LocalTime.of(14, 0));
        LocalDateTime bOverlapStart = LocalDateTime.of(d1, LocalTime.of(11, 0));

        assertFalse(ValidationUtil.intervalsOverlap(aStart, aEnd, bTouch, bTouchEnd));
        assertTrue(ValidationUtil.intervalsOverlap(aStart, aEnd, bOverlapStart, bTouchEnd));
    }

    @Test
    void parsesAmountsAndQuantities() {
        assertEquals(new BigDecimal("2500.50"),
                ValidationUtil.parseNonNegativeAmount("2500.50", "Budget"));
        assertThrows(IllegalArgumentException.class,
                () -> ValidationUtil.parseNonNegativeAmount("-10", "Budget"));
        assertEquals(42, ValidationUtil.parsePositiveInt("42", "Guests"));
        assertThrows(IllegalArgumentException.class,
                () -> ValidationUtil.parsePositiveInt("0", "Guests"));
    }
}
