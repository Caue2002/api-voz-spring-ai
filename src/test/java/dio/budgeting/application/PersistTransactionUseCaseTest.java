package dio.budgeting.application;

import dio.budgeting.application.input.PersistTransactionInput;
import dio.budgeting.application.output.TransactionOutput;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.DomainException;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PersistTransactionUseCaseTest {

    @Mock
    TransactionRepository transactionRepository;

    @InjectMocks
    PersistTransactionUseCase useCase;

    @Test
    void should_persistAndReturnOutput_when_inputIsValid() {
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        var input = new PersistTransactionInput("Mercado", 8050, Category.GROCERIES);
        TransactionOutput output = useCase.execute(input);

        assertThat(output.description()).isEqualTo("Mercado");
        assertThat(output.value()).isEqualTo(80.50);
        assertThat(output.category()).isEqualTo("GROCERIES");
        assertThat(output.id()).isNotBlank();
    }

    @Test
    void should_throwDomainException_when_amountIsInvalid() {
        var input = new PersistTransactionInput("Mercado", -10, Category.GROCERIES);

        assertThatThrownBy(() -> useCase.execute(input))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void should_throwDomainException_when_descriptionIsBlank() {
        var input = new PersistTransactionInput("", 8050, Category.GROCERIES);

        assertThatThrownBy(() -> useCase.execute(input))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void should_saveTransactionWithCorrectFields() {
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        useCase.execute(new PersistTransactionInput("Restaurante", 5230, Category.RESTAURANT));

        var captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(captor.capture());
        assertThat(captor.getValue().getAmount()).isEqualTo(5230);
        assertThat(captor.getValue().getCategory()).isEqualTo(Category.RESTAURANT);
    }
}
