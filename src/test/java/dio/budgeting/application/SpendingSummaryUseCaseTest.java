package dio.budgeting.application;

import dio.budgeting.application.output.SpendingSummaryOutput;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SpendingSummaryUseCaseTest {

    @Mock
    TransactionRepository transactionRepository;

    @InjectMocks
    SpendingSummaryUseCase useCase;

    @Test
    void should_aggregateTotals_when_transactionsExist() {
        var transactions = List.of(
                new Transaction("Mercado", 8050, Category.GROCERIES),
                new Transaction("Padaria", 1500, Category.GROCERIES),
                new Transaction("Farmácia", 4990, Category.PHARMA));

        when(transactionRepository.findAllByCreatedAtBetween(any(), any())).thenReturn(transactions);

        var summary = useCase.execute(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));

        assertThat(summary.totalAmount()).isEqualTo(145.40);
        assertThat(summary.transactionCount()).isEqualTo(3);
        assertThat(summary.totalByCategory())
                .containsEntry("GROCERIES", 95.50)
                .containsEntry("PHARMA", 49.90);
    }

    @Test
    void should_returnEmptySummary_when_noTransactionsInPeriod() {
        when(transactionRepository.findAllByCreatedAtBetween(any(), any())).thenReturn(List.of());

        var summary = useCase.execute(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));

        assertThat(summary.totalAmount()).isZero();
        assertThat(summary.transactionCount()).isZero();
        assertThat(summary.totalByCategory()).isEmpty();
    }

    @Test
    void should_queryRepositoryWithInclusiveEndDate() {
        var start = LocalDate.of(2026, 12, 1);
        var end = LocalDate.of(2026, 12, 10);
        when(transactionRepository.findAllByCreatedAtBetween(any(), any())).thenReturn(List.of());

        useCase.execute(start, end);

        var captorStart = org.mockito.ArgumentCaptor.forClass(Instant.class);
        var captorEnd = org.mockito.ArgumentCaptor.forClass(Instant.class);
        verify(transactionRepository).findAllByCreatedAtBetween(captorStart.capture(), captorEnd.capture());
        assertThat(captorEnd.getValue()).isAfter(captorStart.getValue());
    }
}
