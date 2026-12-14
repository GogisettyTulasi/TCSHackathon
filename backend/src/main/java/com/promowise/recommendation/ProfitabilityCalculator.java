package com.promowise.recommendation;

import org.springframework.stereotype.Component;

@Component
public class ProfitabilityCalculator {

    public static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public ProfitMetrics calculate(
        double sellingPrice,
        double unitCost,
        double discountPercentage,
        int predictedDemand,
        int availableStock
    ) {
        double discountedPrice = round2(sellingPrice * (1.0 - (discountPercentage / 100.0)));
        double unitProfit = round2(discountedPrice - unitCost);
        int achievableUnits = Math.max(0, Math.min(predictedDemand, availableStock));
        double expectedRevenue = round2(achievableUnits * discountedPrice);
        double grossProfit = round2(achievableUnits * unitProfit);
        double profitMargin = expectedRevenue > 0.0
            ? round2((grossProfit / expectedRevenue) * 100.0)
            : 0.0;

        return new ProfitMetrics(
            discountedPrice,
            unitProfit,
            predictedDemand,
            achievableUnits,
            expectedRevenue,
            grossProfit,
            profitMargin
        );
    }

    public record ProfitMetrics(
        double discountedPrice,
        double unitProfit,
        int predictedDemand,
        int achievableUnitsSold,
        double expectedRevenue,
        double grossProfit,
        double profitMarginPercent
    ) {}
}
