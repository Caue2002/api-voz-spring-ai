package dio.budgeting.infrastructure.http;

import dio.budgeting.application.ListTransactionsByCategoryUseCase;
import dio.budgeting.application.PersistTransactionUseCase;
import dio.budgeting.application.SpendingSummaryUseCase;
import dio.budgeting.application.output.TransactionOutput;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionId;
import dio.budgeting.domain.TransactionNotFoundException;
import dio.budgeting.domain.TransactionRepository;
import dio.budgeting.infrastructure.ai.VoiceTransactionAssistant;
import dio.budgeting.infrastructure.http.request.TransactionRequest;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionControllerTest {

    @Mock
    PersistTransactionUseCase persistTransactionUseCase;
    @Mock
    ListTransactionsByCategoryUseCase listTransactionsByCategoryUseCase;
    @Mock
    SpendingSummaryUseCase spendingSummaryUseCase;
    @Mock
    TransactionRepository transactionRepository;
    @Mock
    VoiceTransactionAssistant voiceAssistant;

    private TransactionController controller;

    @BeforeEach
    void setUp() {
        controller = new TransactionController(
                persistTransactionUseCase,
                listTransactionsByCategoryUseCase,
                spendingSummaryUseCase,
                transactionRepository,
                voiceAssistant,
                new SimpleMeterRegistry());
    }

    @Test
    void should_returnCreatedResponse_when_creatingTransaction() {
        var transaction = new Transaction("Mercado", 8050, Category.GROCERIES);
        when(persistTransactionUseCase.execute(any())).thenReturn(TransactionOutput.from(transaction));

        var response = controller.createTransaction(
                new TransactionRequest("Mercado", Category.GROCERIES, 8050));

        assertThat(response.description()).isEqualTo("Mercado");
        assertThat(response.amount()).isEqualTo(80.50);
        assertThat(response.category()).isEqualTo("GROCERIES");
    }

    @Test
    void should_listAllTransactions() {
        var transaction = new Transaction("Mercado", 8050, Category.GROCERIES);
        when(transactionRepository.findAll()).thenReturn(List.of(transaction));

        var response = controller.listAllTransactions();

        assertThat(response).hasSize(1);
        assertThat(response.getFirst().description()).isEqualTo("Mercado");
    }

    @Test
    void should_listByCategory() {
        var output = TransactionOutput.from(new Transaction("Mercado", 8050, Category.GROCERIES));
        when(listTransactionsByCategoryUseCase.execute(Category.GROCERIES)).thenReturn(List.of(output));

        var response = controller.readTransactions(Category.GROCERIES);

        assertThat(response).hasSize(1);
    }

    @Test
    void should_returnSummary() {
        var start = LocalDate.of(2026, 12, 1);
        var end = LocalDate.of(2026, 12, 31);
        var summary = dio.budgeting.application.output.SpendingSummaryOutput.from(
                List.of(new Transaction("Mercado", 8050, Category.GROCERIES)));
        when(spendingSummaryUseCase.execute(start, end)).thenReturn(summary);

        var response = controller.spendingSummary(start, end);

        assertThat(response.totalAmount()).isEqualTo(80.50);
        assertThat(response.transactionCount()).isEqualTo(1);
    }

    @Test
    void should_deleteTransaction_when_idExists() {
        var id = UUID.randomUUID();
        var transaction = new Transaction(new TransactionId(id), "Mercado", 8050, Category.GROCERIES, Instant.now());
        when(transactionRepository.findById(new TransactionId(id))).thenReturn(Optional.of(transaction));

        controller.deleteTransaction(id);

        verify(transactionRepository).deleteById(new TransactionId(id));
    }

    @Test
    void should_throwNotFound_when_deletingUnknownId() {
        var id = UUID.randomUUID();
        when(transactionRepository.findById(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> controller.deleteTransaction(id))
                .isInstanceOf(TransactionNotFoundException.class);
    }

    @Test
    void should_returnAudioBytes_when_processingVoiceCommand() {
        var file = new MockMultipartFile("file", "audio.m4a", "audio/mp4", new byte[]{1, 2, 3});
        when(voiceAssistant.processAudio(any())).thenReturn(new byte[]{9, 9, 9});

        var response = controller.processVoiceCommand(file);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).containsExactly(9, 9, 9);
    }
}
