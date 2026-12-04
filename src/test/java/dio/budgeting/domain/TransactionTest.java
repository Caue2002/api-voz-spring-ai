package dio.budgeting.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransactionTest {

    @Test
    void should_createTransaction_when_dataIsValid() {
        var transaction = new Transaction("Mercado", 8050, Category.GROCERIES);

        assertThat(transaction.getId()).isNotNull();
        assertThat(transaction.getDescription()).isEqualTo("Mercado");
        assertThat(transaction.getAmount()).isEqualTo(8050);
        assertThat(transaction.getCategory()).isEqualTo(Category.GROCERIES);
        assertThat(transaction.getCreatedAt()).isNotNull();
    }

    @Test
    void should_trimDescription_when_creating() {
        var transaction = new Transaction("  Mercado  ", 8050, Category.GROCERIES);

        assertThat(transaction.getDescription()).isEqualTo("Mercado");
    }

    @Test
    void should_throwDomainException_when_descriptionIsBlank() {
        assertThatThrownBy(() -> new Transaction("   ", 8050, Category.GROCERIES))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("descrição");
    }

    @Test
    void should_throwDomainException_when_descriptionIsNull() {
        assertThatThrownBy(() -> new Transaction(null, 8050, Category.GROCERIES))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void should_throwDomainException_when_amountIsZero() {
        assertThatThrownBy(() -> new Transaction("Mercado", 0, Category.GROCERIES))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("maior que zero");
    }

    @Test
    void should_throwDomainException_when_amountIsNegative() {
        assertThatThrownBy(() -> new Transaction("Mercado", -100, Category.GROCERIES))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void should_throwDomainException_when_categoryIsNull() {
        assertThatThrownBy(() -> new Transaction("Mercado", 8050, null))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("categoria");
    }

    @Test
    void should_restoreTransaction_when_allFieldsProvided() {
        var id = new TransactionId();
        var createdAt = Instant.parse("2026-01-15T10:00:00Z");

        var transaction = new Transaction(id, "Farmácia", 4990, Category.PHARMA, createdAt);

        assertThat(transaction.getId()).isEqualTo(id);
        assertThat(transaction.getCreatedAt()).isEqualTo(createdAt);
    }
}
