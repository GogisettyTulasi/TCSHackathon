package com.promowise.customer;

import com.promowise.dto.CustomerDtos.*;
import com.promowise.entity.Customer;
import com.promowise.entity.CustomerSegment;
import com.promowise.entity.Product;
import com.promowise.entity.Transaction;
import com.promowise.repository.CustomerRepository;
import com.promowise.repository.ProductRepository;
import com.promowise.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final TransactionRepository transactionRepository;
    private final ProductRepository productRepository;

    public CustomerService(
        CustomerRepository customerRepository,
        TransactionRepository transactionRepository,
        ProductRepository productRepository
    ) {
        this.customerRepository = customerRepository;
        this.transactionRepository = transactionRepository;
        this.productRepository = productRepository;
    }

    public List<CustomerDto> getAllCustomers(String segmentFilter, String search) {
        List<Customer> customers = customerRepository.findAll();
        return customers.stream()
            .filter(c -> segmentFilter == null || segmentFilter.isBlank() || segmentFilter.equalsIgnoreCase("ALL")
                || c.getSegment().name().equalsIgnoreCase(segmentFilter))
            .filter(c -> search == null || search.isBlank()
                || c.getName().toLowerCase().contains(search.toLowerCase())
                || c.getEmail().toLowerCase().contains(search.toLowerCase())
                || c.getRegion().toLowerCase().contains(search.toLowerCase())
                || (c.getPreferredCategories() != null && c.getPreferredCategories().toLowerCase().contains(search.toLowerCase())))
            .sorted(Comparator.comparingDouble(Customer::getMonetaryValue).reversed())
            .map(this::toDto)
            .toList();
    }

    public List<CustomerSegmentSummaryDto> getSegmentSummaries() {
        List<Customer> all = customerRepository.findAll();
        long total = Math.max(1, all.size());
        Map<CustomerSegment, List<Customer>> grouped = all.stream()
            .collect(Collectors.groupingBy(Customer::getSegment));

        List<CustomerSegmentSummaryDto> summaries = new ArrayList<>();
        for (CustomerSegment seg : CustomerSegment.values()) {
            List<Customer> group = grouped.getOrDefault(seg, List.of());
            long count = group.size();
            double pct = round2((count * 100.0) / total);
            double avgSpend = round2(group.stream().mapToDouble(Customer::getMonetaryValue).average().orElse(0.0));
            double avgAov = round2(group.stream().mapToDouble(Customer::getAverageOrderValue).average().orElse(0.0));
            double avgFreq = round2(group.stream().mapToDouble(Customer::getPurchaseFrequencyPerMonth).average().orElse(0.0));
            double avgRecency = round2(group.stream().mapToDouble(Customer::getRecencyDays).average().orElse(0.0));
            double avgDiscSens = round2(group.stream().mapToDouble(Customer::getDiscountSensitivity).average().orElse(0.0));

            Map<String, Long> catCounts = new HashMap<>();
            for (Customer c : group) {
                if (c.getPreferredCategories() == null) continue;
                for (String cat : c.getPreferredCategories().split(",")) {
                    String trimmed = cat.trim();
                    if (!trimmed.isEmpty()) catCounts.merge(trimmed, 1L, Long::sum);
                }
            }
            List<String> topCategories = catCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(3)
                .map(Map.Entry::getKey)
                .toList();

            summaries.add(new CustomerSegmentSummaryDto(
                seg.name(),
                seg.getDisplayName(),
                count,
                pct,
                avgSpend,
                avgAov,
                avgFreq,
                avgRecency,
                avgDiscSens,
                topCategories,
                segmentDescription(seg),
                segmentStrategy(seg)
            ));
        }
        return summaries;
    }

    public CustomerDetailDto getCustomerDetail(Long id) {
        Customer customer = customerRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Customer not found with id: " + id));
        List<Transaction> txns = transactionRepository.findByCustomerIdWithDetails(id);

        List<CustomerTransactionItemDto> items = txns.stream()
            .map(t -> new CustomerTransactionItemDto(
                t.getId(),
                t.getOrderNumber(),
                t.getProduct().getId(),
                t.getProduct().getName(),
                t.getProduct().getCategory(),
                t.getStore().getName(),
                t.getStore().getRegion(),
                t.getQuantity(),
                t.getUnitPrice(),
                t.getDiscountPercent(),
                t.getTotalAmount(),
                t.getTransactionDate()
            ))
            .toList();

        Map<String, Double> categorySpending = new LinkedHashMap<>();
        for (Transaction t : txns) {
            categorySpending.merge(t.getProduct().getCategory(), round2(t.getTotalAmount()), (a, b) -> round2(a + b));
        }

        List<String> preferredCats = parseCategories(customer.getPreferredCategories());
        List<String> recProducts = productRepository.findAll().stream()
            .filter(p -> preferredCats.stream().anyMatch(cat -> p.getCategory().equalsIgnoreCase(cat)))
            .map(Product::getName)
            .limit(4)
            .toList();

        return new CustomerDetailDto(toDto(customer), items, categorySpending, recProducts);
    }

    public CustomerDto toDto(Customer c) {
        String label = c.getDiscountSensitivity() >= 0.65 ? "HIGH"
            : (c.getDiscountSensitivity() >= 0.35 ? "MEDIUM" : "LOW");
        return new CustomerDto(
            c.getId(),
            c.getName(),
            c.getEmail(),
            c.getRegion(),
            c.getSegment().name(),
            c.getSegment().getDisplayName(),
            c.getRecencyDays(),
            c.getFrequency(),
            round2(c.getMonetaryValue()),
            round2(c.getAverageOrderValue()),
            round2(c.getPurchaseFrequencyPerMonth()),
            parseCategories(c.getPreferredCategories()),
            round2(c.getDiscountSensitivity()),
            label,
            c.getLastPurchaseDate(),
            c.isSyntheticData()
        );
    }

    private List<String> parseCategories(String raw) {
        if (raw == null || raw.isBlank()) return List.of();
        return Arrays.stream(raw.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .toList();
    }

    private String segmentDescription(CustomerSegment seg) {
        return switch (seg) {
            case LOYAL -> "Frequent repeat buyers with strong recency and steady multi-category engagement.";
            case HIGH_VALUE -> "Top revenue contributors with high average order values and low discount dependency.";
            case DISCOUNT_SENSITIVE -> "Price-elastic shoppers whose purchase spikes align strongly with promotional offers.";
            case NEW -> "Recently acquired shoppers with 1-2 orders and high onboarding conversion potential.";
            case INACTIVE -> "Previously active buyers with 85+ days since their last purchase requiring win-back.";
            case POTENTIAL_LOYAL -> "Growing mid-frequency buyers showing positive momentum toward loyal tier.";
        };
    }

    private String segmentStrategy(CustomerSegment seg) {
        return switch (seg) {
            case LOYAL -> "Offer exclusive early access or modest 10-12% loyalty bundles on high-margin stock.";
            case HIGH_VALUE -> "Avoid deep discounting; focus on limited-edition bundles and premium category affinities.";
            case DISCOUNT_SENSITIVE -> "Target with 20-25% clearance promotions on overstocked, healthy-margin items.";
            case NEW -> "Run 12-15% second-order welcome incentives in preferred entry categories.";
            case INACTIVE -> "Deploy targeted win-back offers (18-22%) paired with top regional bestsellers.";
            case POTENTIAL_LOYAL -> "Nudge repeat cadence with 12-18% cross-category affinity recommendations.";
        };
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
