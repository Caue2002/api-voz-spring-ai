package dio.budgeting.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository {
    Transaction save(Transaction transaction);

    Optional<Transaction> findById(TransactionId id);

    List<Transaction> findAll();

    List<Transaction> findAllByCategory(Category category);

    List<Transaction> findAllByCreatedAtBetween(Instant start, Instant end);

    void deleteById(TransactionId id);
}
