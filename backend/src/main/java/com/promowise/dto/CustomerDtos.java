package com.promowise.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class CustomerDtos {

    private CustomerDtos() {}

    public record CustomerDto(
        Long id,
        String name,
        String email,
        String region,
        String segment,
        String segmentDisplayName,
        int recencyDays,
        int frequency,
        double monetaryValue,
        double averageOrderValue,
        double purchaseFrequencyPerMonth,
        List<String> preferredCategories,
        double discountSensitivity,
        String discountSensitivityLabel,
        LocalDate lastPurchaseDate,
        boolean syntheticData
    ) {}

    public record CustomerSegmentSummaryDto(
        String segment,
        String displayName,
        long customerCount,
        double percentage,
        double averageSpending,
        double averageOrderValue,
        double purchaseFrequency,
        double averageRecencyDays,
        double averageDiscountSensitivity,
        List<String> preferredCategories,
        String description,
        String recommendedStrategy
    ) {}

    public record CustomerTransactionItemDto(
        Long id,
        String orderNumber,
        Long productId,
        String productName,
        String category,
        String storeName,
        String region,
        int quantity,
        double unitPrice,
        double discountPercent,
        double totalAmount,
        LocalDateTime transactionDate
    ) {}

    public record CustomerDetailDto(
        CustomerDto customer,
        List<CustomerTransactionItemDto> recentTransactions,
        Map<String, Double> categorySpending,
        List<String> recommendedProducts
    ) {}
}
