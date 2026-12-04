package dio.budgeting.infrastructure.http.response;

import dio.budgeting.application.output.SpendingSummaryOutput;
import dio.budgeting.application.output.TransactionOutput;
import dio.budgeting.domain.Transaction;

public record TransactionResponse(String id, String category, String description, double amount, String createdAt) {
    public static TransactionResponse from(TransactionOutput output) {
        return new TransactionResponse(output.id(), output.category(), output.description(), output.value(),
                output.createdAt() != null ? output.createdAt().toString() : null);
    }

    public static TransactionResponse fromDomain(Transaction transaction) {
        return new TransactionResponse(
                transaction.getId().uuid().toString(),
                transaction.getCategory().name(),
                transaction.getDescription(),
                dio.budgeting.application.output.TransactionOutput.toReais(transaction.getAmount()),
                transaction.getCreatedAt().toString());
    }
}
