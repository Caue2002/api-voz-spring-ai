package dio.budgeting.application.output;

import dio.budgeting.domain.Transaction;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record SpendingSummaryOutput(double totalAmount,
                                     int transactionCount,
                                     Map<String, Double> totalByCategory) {
    public static SpendingSummaryOutput from(List<Transaction> transactions) {
        var totalByCategory = transactions.stream()
                .collect(Collectors.groupingBy(
                        t -> t.getCategory().name(),
                        Collectors.summingLong(Transaction::getAmount)));

        var totalAmount = transactions.stream().mapToLong(Transaction::getAmount).sum();

        var byCategory = totalByCategory.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> TransactionOutput.toReais(e.getValue())));

        return new SpendingSummaryOutput(
                TransactionOutput.toReais(totalAmount),
                transactions.size(),
                byCategory);
    }
}
