package dio.budgeting.domain;

import lombok.Getter;

import java.time.Instant;

@Getter
public class Transaction {
    private final TransactionId id;
    private final String description;
    private final long amount;
    private final Category category;
    private final Instant createdAt;

    public Transaction(String description, long amount, Category category) {
        this(new TransactionId(), description, amount, category, Instant.now());
    }

    public Transaction(TransactionId id, String description, long amount, Category category, Instant createdAt) {
        if (description == null || description.isBlank()) {
            throw new DomainException("A descrição da transação não pode ser vazia.");
        }
        if (amount <= 0) {
            throw new DomainException("O valor da transação deve ser maior que zero.");
        }
        if (category == null) {
            throw new DomainException("A categoria da transação é obrigatória.");
        }
        this.id = id;
        this.description = description.trim();
        this.amount = amount;
        this.category = category;
        this.createdAt = createdAt;
    }
}
