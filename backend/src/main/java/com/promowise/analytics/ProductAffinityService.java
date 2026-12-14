package com.promowise.analytics;

import com.promowise.dto.AnalyticsDtos.ProductAffinityDto;
import com.promowise.entity.Transaction;
import com.promowise.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class ProductAffinityService {

    private final TransactionRepository transactionRepository;

    public ProductAffinityService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    public List<ProductAffinityDto> computeProductAffinities(int limit) {
        List<Transaction> txns = transactionRepository.findAllWithDetails();
        Map<String, Set<String>> orderToProducts = new HashMap<>();
        Map<String, Long> productCounts = new HashMap<>();

        for (Transaction t : txns) {
            String productName = t.getProduct().getName();
            orderToProducts.computeIfAbsent(t.getOrderNumber(), k -> new LinkedHashSet<>()).add(productName);
            productCounts.merge(productName, 1L, Long::sum);
        }

        Map<String, Long> pairCounts = new HashMap<>();
        for (Set<String> products : orderToProducts.values()) {
            if (products.size() < 2) continue;
            List<String> list = new ArrayList<>(products);
            Collections.sort(list);
            for (int i = 0; i < list.size(); i++) {
                for (int j = i + 1; j < list.size(); j++) {
                    String key = list.get(i) + "|||" + list.get(j);
                    pairCounts.merge(key, 1L, Long::sum);
                }
            }
        }

        List<ProductAffinityDto> results = new ArrayList<>();
        for (Map.Entry<String, Long> entry : pairCounts.entrySet()) {
            String[] parts = entry.getKey().split("\\|\\|\\|");
            String p1 = parts[0];
            String p2 = parts[1];
            long coCount = entry.getValue();
            long denom = Math.max(1L, Math.min(productCounts.getOrDefault(p1, 1L), productCounts.getOrDefault(p2, 1L)));
            double score = Math.min(0.99, Math.round(((double) coCount / denom) * 100.0) / 100.0);
            results.add(new ProductAffinityDto(p1, p2, coCount, score));
        }

        results.sort(Comparator.comparingLong(ProductAffinityDto::coOccurrenceCount).reversed()
            .thenComparing(Comparator.comparingDouble(ProductAffinityDto::affinityScore).reversed()));

        return results.stream().limit(limit).toList();
    }
}
