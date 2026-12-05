package com.eventsphere.validation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

/**
 * Reusable input and scheduling validation utilities.
 */
public final class ValidationUtil {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^[+]?[0-9\\s\\-()]{7,20}$");

    private ValidationUtil() {
    }

    public static void requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
    }

    public static void validateEmail(String email) {
        requireNonBlank(email, "Email");
        if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
    }

    public static void validatePhone(String phone) {
        requireNonBlank(phone, "Phone Number");
        if (!PHONE_PATTERN.matcher(phone.trim()).matches()) {
            throw new IllegalArgumentException("Please enter a valid phone number (7-20 digits/symbols).");
        }
    }

    public static BigDecimal parseNonNegativeAmount(String raw, String fieldName) {
        requireNonBlank(raw, fieldName);
        try {
            BigDecimal amount = new BigDecimal(raw.trim());
            if (amount.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException(fieldName + " cannot be negative.");
            }
            return amount;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a valid decimal number.");
        }
    }

    public static int parsePositiveInt(String raw, String fieldName) {
        requireNonBlank(raw, fieldName);
        try {
            int value = Integer.parseInt(raw.trim());
            if (value <= 0) {
                throw new IllegalArgumentException(fieldName + " must be greater than zero.");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a whole number.");
        }
    }

    public static LocalTime parseTime(String raw, String fieldName) {
        requireNonBlank(raw, fieldName);
        try {
            return LocalTime.parse(raw.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(fieldName + " must use HH:mm format (e.g., 09:30).");
        }
    }

    public static void validateScheduleWindow(LocalDate startDate, LocalDate endDate, LocalTime startTime, LocalTime endTime) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("Start date and end date are required.");
        }
        if (startTime == null || endTime == null) {
            throw new IllegalArgumentException("Start time and end time are required.");
        }
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("End date cannot be earlier than start date.");
        }
        LocalDateTime startDt = LocalDateTime.of(startDate, startTime);
        LocalDateTime endDt = LocalDateTime.of(endDate, endTime);
        if (!endDt.isAfter(startDt)) {
            throw new IllegalArgumentException("End date/time must be strictly after start date/time.");
        }
    }

    /**
     * Checks whether two date-time intervals [startA, endA] and [startB, endB] overlap.
     */
    public static boolean intervalsOverlap(LocalDateTime startA, LocalDateTime endA,
                                           LocalDateTime startB, LocalDateTime endB) {
        return startA.isBefore(endB) && startB.isBefore(endA);
    }
}
