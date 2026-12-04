package dio.budgeting.infrastructure.persistence.repository;

import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionRepository;
import dio.budgeting.infrastructure.persistence.entity.TransactionEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(JpaTransactionRepository.class)
class JpaTransactionRepositoryTest {

    @Autowired
    TransactionRepository transactionRepository;

    @Autowired
    TransactionEntityRepository transactionEntityRepository;

    @Test
    void should_persistAndFindById() {
        var saved = transactionRepository.save(new Transaction("Mercado", 8050, Category.GROCERIES));

        var found = transactionRepository.findById(saved.getId());

        assertThat(found).isPresent();
        assertThat(found.get().getDescription()).isEqualTo("Mercado");
        assertThat(found.get().getAmount()).isEqualTo(8050);
        assertThat(found.get().getCreatedAt()).isNotNull();
    }

    @Test
    void should_findAllByCategory() {
        transactionRepository.save(new Transaction("Mercado", 8050, Category.GROCERIES));
        transactionRepository.save(new Transaction("Farmácia", 4990, Category.PHARMA));

        var groceries = transactionRepository.findAllByCategory(Category.GROCERIES);

        assertThat(groceries).hasSize(1);
        assertThat(groceries.getFirst().getDescription()).isEqualTo("Mercado");
    }

    @Test
    void should_findAllByCreatedAtBetween() {
        var now = Instant.now();

        transactionEntityRepository.save(new TransactionEntity(
                UUID.randomUUID(), "Antigo", 1000, Category.OTHER,
                now.minus(10, ChronoUnit.DAYS)));
        transactionEntityRepository.save(new TransactionEntity(
                UUID.randomUUID(), "Recente", 2000, Category.OTHER, now));

        var result = transactionRepository.findAllByCreatedAtBetween(
                now.minus(1, ChronoUnit.DAYS), now.plus(1, ChronoUnit.DAYS));

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getDescription()).isEqualTo("Recente");
    }

    @Test
    void should_deleteById() {
        var saved = transactionRepository.save(new Transaction("Mercado", 8050, Category.GROCERIES));

        transactionRepository.deleteById(saved.getId());

        assertThat(transactionRepository.findById(saved.getId())).isEmpty();
    }

    @Test
    void should_findAll() {
        transactionRepository.save(new Transaction("A", 100, Category.GROCERIES));
        transactionRepository.save(new Transaction("B", 200, Category.PHARMA));

        List<Transaction> all = transactionRepository.findAll();

        assertThat(all).hasSize(2);
    }
}
