package dio.budgeting.application;

import dio.budgeting.application.output.SpendingSummaryOutput;
import dio.budgeting.application.output.TransactionOutput;
import dio.budgeting.domain.TransactionRepository;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
public class SpendingSummaryUseCase {
    private final TransactionRepository transactionRepository;

    public SpendingSummaryUseCase(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @Tool(name = "get-spending-summary", description = "Resume os gastos em um período: total gasto, quantidade de transações e total por categoria")
    public SpendingSummaryOutput execute(
            @ToolParam(description = "Data inicial do período no formato ISO (AAAA-MM-DD)") LocalDate startDate,
            @ToolParam(description = "Data final do período no formato ISO (AAAA-MM-DD), inclusive") LocalDate endDate) {
        var zone = ZoneId.systemDefault();
        var start = startDate.atStartOfDay(zone).toInstant();
        var end = endDate.plusDays(1).atStartOfDay(zone).toInstant();

        var transactions = transactionRepository.findAllByCreatedAtBetween(start, end);

        return SpendingSummaryOutput.from(transactions);
    }

    @Tool(name = "list-transactions-by-period", description = "Lista as transações financeiras em um período")
    public List<TransactionOutput> listByPeriod(
            @ToolParam(description = "Data inicial do período no formato ISO (AAAA-MM-DD)") LocalDate startDate,
            @ToolParam(description = "Data final do período no formato ISO (AAAA-MM-DD), inclusive") LocalDate endDate) {
        var zone = ZoneId.systemDefault();
        var start = startDate.atStartOfDay(zone).toInstant();
        var end = endDate.plusDays(1).atStartOfDay(zone).toInstant();

        return transactionRepository.findAllByCreatedAtBetween(start, end).stream()
                .map(TransactionOutput::from)
                .toList();
    }
}
