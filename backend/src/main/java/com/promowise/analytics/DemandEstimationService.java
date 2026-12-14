package com.promowise.analytics;

import com.promowise.entity.Customer;
import com.promowise.entity.CustomerSegment;
import com.promowise.entity.Product;
import com.promowise.entity.Transaction;
import com.promowise.repository.CustomerRepository;
import com.promowise.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DemandEstimationService {

    private final TransactionRepository transactionRepository;
    private final CustomerRepository customerRepository;

    public DemandEstimationService(
        TransactionRepository transactionRepository,
        CustomerRepository customerRepository
    ) {
        this.transactionRepository = transactionRepository;
        this.customerRepository = customerRepository;
    }

    public int estimateBaselineDemand(Product product, String region) {
        List<Transaction> txns = transactionRepository.findAllWithDetails();
        LocalDateTime cutoff90 = LocalDateTime.now().minusDays(90);

        long historical90DayUnits = txns.stream()
            .filter(t -> t.getProduct().getId().equals(product.getId()))
            .filter(t -> region == null || region.equalsIgnoreCase("ALL")
                || t.getStore().getRegion().equalsIgnoreCase(region))
            .filter(t -> t.getTransactionDate().isAfter(cutoff90))
            .mapToLong(Transaction::getQuantity)
            .sum();

        int regionalBase = (region == null || region.equalsIgnoreCase("ALL"))
            ? product.getBaseMonthlyDemand()
            : Math.max(8, product.getBaseMonthlyDemand() / 3);

        if (historical90DayUnits == 0) {
            return regionalBase;
        }
        int monthlyObserved = (int) Math.round(historical90DayUnits / 3.0);
        return Math.max(5, (int) Math.round(0.65 * monthlyObserved + 0.35 * regionalBase));
    }

    public int estimatePromotionalDemand(
        Product product,
        CustomerSegment segment,
        String region,
        double discountPercentage,
        int durationDays
    ) {
        int monthlyBase = estimateBaselineDemand(product, region);
        double durationFactor = Math.max(0.2, durationDays / 30.0);

        List<Customer> segmentCustomers = customerRepository.findBySegment(segment);
        long regionSegmentCount = segmentCustomers.stream()
            .filter(c -> region == null || region.equalsIgnoreCase("ALL")
                || c.getRegion().equalsIgnoreCase(region))
            .count();

        double avgDiscountSensitivity = segmentCustomers.stream()
            .mapToDouble(Customer::getDiscountSensitivity)
            .average()
            .orElse(0.5);

        long categoryAffinityCount = segmentCustomers.stream()
            .filter(c -> c.getPreferredCategories() != null
                && c.getPreferredCategories().toLowerCase().contains(product.getCategory().toLowerCase()))
            .count();

        double affinityBoost = segmentCustomers.isEmpty()
            ? 1.0
            : 1.0 + (0.35 * ((double) categoryAffinityCount / segmentCustomers.size()));

        double segmentScale = switch (segment) {
            case HIGH_VALUE -> 1.15;
            case LOYAL -> 1.25;
            case DISCOUNT_SENSITIVE -> 1.30;
            case POTENTIAL_LOYAL -> 1.10;
            case NEW -> 0.85;
            case INACTIVE -> 0.70;
        };

        double regionPresenceFactor = (region == null || region.equalsIgnoreCase("ALL"))
            ? 1.0
            : Math.max(0.75, Math.min(1.45, 0.75 + (regionSegmentCount * 0.12)));

        // Price elasticity response: higher sensitivity amplifies discount lift
        double elasticity = 1.0 + (avgDiscountSensitivity * 1.45);
        double discountLift = 1.0 + ((discountPercentage / 100.0) * elasticity * 2.1);

        double estimated = monthlyBase * durationFactor * segmentScale * affinityBoost * regionPresenceFactor * discountLift;
        return Math.max(1, (int) Math.round(estimated));
    }
}
