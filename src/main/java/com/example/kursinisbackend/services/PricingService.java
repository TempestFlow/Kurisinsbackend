package com.example.kursinisbackend.services;

import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Service for dynamic pricing calculations.
 * Requirement 13: Prices are higher during peak hours, lower during off-peak.
 */
@Service
public class PricingService {

    // Peak hour time ranges
    private static final LocalTime LUNCH_PEAK_START = LocalTime.of(11, 0);
    private static final LocalTime LUNCH_PEAK_END = LocalTime.of(14, 0);
    private static final LocalTime DINNER_PEAK_START = LocalTime.of(18, 0);
    private static final LocalTime DINNER_PEAK_END = LocalTime.of(21, 0);

    // Price multipliers
    private static final double PEAK_HOUR_MULTIPLIER = 1.20;      // +20% during peak
    private static final double OFF_PEAK_MULTIPLIER = 0.90;       // -10% during very off-peak (e.g., 3-5 PM)
    private static final double NORMAL_MULTIPLIER = 1.0;

    // Off-peak time range (afternoon lull)
    private static final LocalTime OFF_PEAK_START = LocalTime.of(14, 30);
    private static final LocalTime OFF_PEAK_END = LocalTime.of(17, 30);

    /**
     * Check if current time is peak hour
     */
    public boolean isPeakHour() {
        LocalTime now = LocalTime.now();
        return isWithinRange(now, LUNCH_PEAK_START, LUNCH_PEAK_END) ||
               isWithinRange(now, DINNER_PEAK_START, DINNER_PEAK_END);
    }

    /**
     * Check if current time is off-peak (discount time)
     */
    public boolean isOffPeakHour() {
        LocalTime now = LocalTime.now();
        return isWithinRange(now, OFF_PEAK_START, OFF_PEAK_END);
    }

    /**
     * Get the current price multiplier
     */
    public double getCurrentMultiplier() {
        if (isPeakHour()) {
            return PEAK_HOUR_MULTIPLIER;
        } else if (isOffPeakHour()) {
            return OFF_PEAK_MULTIPLIER;
        }
        return NORMAL_MULTIPLIER;
    }

    /**
     * Get peak hour multiplier value
     */
    public double getPeakHourMultiplier() {
        return PEAK_HOUR_MULTIPLIER;
    }

    /**
     * Get off-peak multiplier value
     */
    public double getOffPeakMultiplier() {
        return OFF_PEAK_MULTIPLIER;
    }

    /**
     * Calculate final price with dynamic pricing applied
     * @param basePrice The base price of the order
     * @return Final price with multiplier applied
     */
    public double calculatePrice(double basePrice) {
        double multiplier = getCurrentMultiplier();
        double finalPrice = basePrice * multiplier;
        // Round to 2 decimal places
        return Math.round(finalPrice * 100.0) / 100.0;
    }

    /**
     * Calculate price with a specific multiplier (for testing/preview)
     */
    public double calculatePrice(double basePrice, double multiplier) {
        double finalPrice = basePrice * multiplier;
        return Math.round(finalPrice * 100.0) / 100.0;
    }

    /**
     * Get pricing info as a formatted message
     */
    public String getPricingMessage() {
        if (isPeakHour()) {
            return String.format("Peak hour pricing active: +%.0f%% surcharge", (PEAK_HOUR_MULTIPLIER - 1) * 100);
        } else if (isOffPeakHour()) {
            return String.format("Off-peak discount active: %.0f%% off!", (1 - OFF_PEAK_MULTIPLIER) * 100);
        }
        return "Regular pricing";
    }

    /**
     * Helper method to check if time is within a range
     */
    private boolean isWithinRange(LocalTime time, LocalTime start, LocalTime end) {
        return !time.isBefore(start) && time.isBefore(end);
    }
}
