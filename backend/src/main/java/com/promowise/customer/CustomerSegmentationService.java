package com.promowise.customer;

import com.promowise.entity.Customer;
import com.promowise.entity.CustomerSegment;
import com.promowise.entity.Transaction;
import com.promowise.repository.CustomerRepository;
import com.promowise.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import smile.clustering.KMeans;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CustomerSegmentationService {

    private final CustomerRepository customerRepository;
    private final TransactionRepository transactionRepository;
    private String lastClusteringMethod = "Smile K-Means + RFM Hybrid";

    public CustomerSegmentationService(
        CustomerRepository customerRepository,
        TransactionRepository transactionRepository
    ) {
        this.customerRepository = customerRepository;
        this.transactionRepository = transactionRepository;
    }

    public String getLastClusteringMethod() {
        return lastClusteringMethod;
    }

    @Transactional
    public void recalculateAllCustomerSegments() {
        List<Customer> customers = customerRepository.findAll();
        if (customers.isEmpty()) return;

        List<Transaction> allTransactions = transactionRepository.findAllWithDetails();
        Map<Long, List<Transaction>> txnsByCustomer = allTransactions.stream()
            .collect(Collectors.groupingBy(t -> t.getCustomer().getId()));

        LocalDate today = LocalDate.now();
        for (Customer customer : customers) {
            List<Transaction> txns = txnsByCustomer.getOrDefault(customer.getId(), List.of());
            updateCustomerRfmMetrics(customer, txns, today);
        }

        // Attempt Smile K-Means clustering on normalized [Recency, Frequency, Monetary, DiscountSensitivity]
        boolean smileSucceeded = applySmileKMeansWithRfmGuardrails(customers);
        if (!smileSucceeded) {
            lastClusteringMethod = "RFM Rule-Based Segmentation (Fallback)";
            for (Customer customer : customers) {
                customer.setSegment(classifyByRfmFallback(customer));
            }
        } else {
            lastClusteringMethod = "Smile K-Means Clustering + RFM Calibration";
        }

        customerRepository.saveAll(customers);
    }

    private void updateCustomerRfmMetrics(Customer customer, List<Transaction> txns, LocalDate today) {
        if (txns.isEmpty()) {
            customer.setRecencyDays(180);
            customer.setFrequency(0);
            customer.setMonetaryValue(0.0);
            customer.setAverageOrderValue(0.0);
            customer.setPurchaseFrequencyPerMonth(0.0);
            customer.setDiscountSensitivity(0.5);
            customer.setPreferredCategories("General");
            customer.setLastPurchaseDate(null);
            return;
        }

        LocalDate latest = txns.stream()
            .map(t -> t.getTransactionDate().toLocalDate())
            .max(LocalDate::compareTo)
            .orElse(today);

        LocalDate earliest = txns.stream()
            .map(t -> t.getTransactionDate().toLocalDate())
            .min(LocalDate::compareTo)
            .orElse(latest);

        int recencyDays = (int) Math.max(0, ChronoUnit.DAYS.between(latest, today));
        Set<String> uniqueOrders = txns.stream().map(Transaction::getOrderNumber).collect(Collectors.toSet());
        int frequency = uniqueOrders.size();
        double monetary = Math.round(txns.stream().mapToDouble(Transaction::getTotalAmount).sum() * 100.0) / 100.0;
        double aov = frequency > 0 ? Math.round((monetary / frequency) * 100.0) / 100.0 : 0.0;

        long spanDays = Math.max(30, ChronoUnit.DAYS.between(earliest, today));
        double freqPerMonth = Math.round((frequency / (spanDays / 30.0)) * 100.0) / 100.0;

        long discountedTxns = txns.stream().filter(t -> t.getDiscountPercent() >= 10.0).count();
        double avgDiscount = txns.stream().mapToDouble(Transaction::getDiscountPercent).average().orElse(0.0);
        double discountSensitivity = Math.min(0.98, Math.max(0.08,
            Math.round((0.55 * ((double) discountedTxns / txns.size()) + 0.45 * Math.min(1.0, avgDiscount / 30.0)) * 100.0) / 100.0));

        Map<String, Double> categorySpend = new HashMap<>();
        for (Transaction t : txns) {
            categorySpend.merge(t.getProduct().getCategory(), t.getTotalAmount(), Double::sum);
        }
        String topCategories = categorySpend.entrySet().stream()
            .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
            .limit(2)
            .map(Map.Entry::getKey)
            .collect(Collectors.joining(", "));

        customer.setRecencyDays(recencyDays);
        customer.setFrequency(frequency);
        customer.setMonetaryValue(monetary);
        customer.setAverageOrderValue(aov);
        customer.setPurchaseFrequencyPerMonth(freqPerMonth);
        customer.setDiscountSensitivity(discountSensitivity);
        customer.setPreferredCategories(topCategories.isBlank() ? "General" : topCategories);
        customer.setLastPurchaseDate(latest);
    }

    private boolean applySmileKMeansWithRfmGuardrails(List<Customer> customers) {
        if (customers.size() < 6) {
            return false;
        }
        try {
            double maxR = Math.max(1.0, customers.stream().mapToDouble(Customer::getRecencyDays).max().orElse(1.0));
            double maxF = Math.max(1.0, customers.stream().mapToDouble(Customer::getFrequency).max().orElse(1.0));
            double maxM = Math.max(1.0, customers.stream().mapToDouble(Customer::getMonetaryValue).max().orElse(1.0));

            double[][] features = new double[customers.size()][4];
            for (int i = 0; i < customers.size(); i++) {
                Customer c = customers.get(i);
                features[i][0] = 1.0 - (c.getRecencyDays() / maxR); // higher = more recent
                features[i][1] = c.getFrequency() / maxF;
                features[i][2] = c.getMonetaryValue() / maxM;
                features[i][3] = c.getDiscountSensitivity();
            }

            KMeans model = KMeans.fit(features, 6);
            int[] labels = model.y;
            double[][] centroids = model.centroids;

            // Map each cluster centroid to the best matching segment, while applying explicit RFM guardrails
            Map<Integer, CustomerSegment> clusterSegmentMap = mapCentroidsToSegments(centroids);

            for (int i = 0; i < customers.size(); i++) {
                Customer c = customers.get(i);
                CustomerSegment rfmGuard = checkStrongRfmSegment(c);
                c.setSegment(rfmGuard != null ? rfmGuard : clusterSegmentMap.getOrDefault(labels[i], classifyByRfmFallback(c)));
            }
            return true;
        } catch (Throwable ex) {
            return false;
        }
    }

    private Map<Integer, CustomerSegment> mapCentroidsToSegments(double[][] centroids) {
        Map<Integer, CustomerSegment> map = new HashMap<>();
        Set<CustomerSegment> assigned = new HashSet<>();

        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < centroids.length; i++) indices.add(i);

        // Highest monetary -> HIGH_VALUE
        int highValIdx = indices.stream().max(Comparator.comparingDouble(i -> centroids[i][2] + centroids[i][1] * 0.3)).orElse(0);
        map.put(highValIdx, CustomerSegment.HIGH_VALUE);
        assigned.add(CustomerSegment.HIGH_VALUE);

        // Lowest recency score (most inactive) -> INACTIVE
        int inactiveIdx = indices.stream().filter(i -> !map.containsKey(i))
            .min(Comparator.comparingDouble(i -> centroids[i][0] + centroids[i][1] * 0.4)).orElse(0);
        map.put(inactiveIdx, CustomerSegment.INACTIVE);
        assigned.add(CustomerSegment.INACTIVE);

        // Highest discount sensitivity -> DISCOUNT_SENSITIVE
        int discIdx = indices.stream().filter(i -> !map.containsKey(i))
            .max(Comparator.comparingDouble(i -> centroids[i][3])).orElse(0);
        map.put(discIdx, CustomerSegment.DISCOUNT_SENSITIVE);
        assigned.add(CustomerSegment.DISCOUNT_SENSITIVE);

        // Highest frequency -> LOYAL
        int loyalIdx = indices.stream().filter(i -> !map.containsKey(i))
            .max(Comparator.comparingDouble(i -> centroids[i][1] + centroids[i][0] * 0.5)).orElse(0);
        map.put(loyalIdx, CustomerSegment.LOYAL);
        assigned.add(CustomerSegment.LOYAL);

        // Remaining 2 clusters -> POTENTIAL_LOYAL and NEW
        List<Integer> remaining = indices.stream().filter(i -> !map.containsKey(i)).toList();
        if (remaining.size() >= 2) {
            int first = remaining.get(0);
            int second = remaining.get(1);
            if (centroids[first][1] >= centroids[second][1]) {
                map.put(first, CustomerSegment.POTENTIAL_LOYAL);
                map.put(second, CustomerSegment.NEW);
            } else {
                map.put(first, CustomerSegment.NEW);
                map.put(second, CustomerSegment.POTENTIAL_LOYAL);
            }
        } else {
            for (int idx : remaining) {
                for (CustomerSegment seg : CustomerSegment.values()) {
                    if (!assigned.contains(seg)) {
                        map.put(idx, seg);
                        assigned.add(seg);
                        break;
                    }
                }
            }
        }
        return map;
    }

    private CustomerSegment checkStrongRfmSegment(Customer c) {
        if (c.getRecencyDays() >= 85) {
            return CustomerSegment.INACTIVE;
        }
        if (c.getFrequency() <= 2 && c.getRecencyDays() <= 35) {
            return CustomerSegment.NEW;
        }
        if (c.getMonetaryValue() >= 1800 && c.getFrequency() >= 6 && c.getDiscountSensitivity() < 0.55) {
            return CustomerSegment.HIGH_VALUE;
        }
        if (c.getDiscountSensitivity() >= 0.65 && c.getFrequency() >= 3) {
            return CustomerSegment.DISCOUNT_SENSITIVE;
        }
        if (c.getFrequency() >= 7 && c.getRecencyDays() <= 25) {
            return CustomerSegment.LOYAL;
        }
        return null;
    }

    private CustomerSegment classifyByRfmFallback(Customer c) {
        CustomerSegment guard = checkStrongRfmSegment(c);
        if (guard != null) return guard;
        if (c.getFrequency() >= 4 && c.getRecencyDays() <= 45) {
            return CustomerSegment.POTENTIAL_LOYAL;
        }
        return CustomerSegment.NEW;
    }
}
