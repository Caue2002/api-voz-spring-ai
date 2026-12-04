package dio.budgeting.infrastructure.http;

import dio.budgeting.application.ListTransactionsByCategoryUseCase;
import dio.budgeting.application.PersistTransactionUseCase;
import dio.budgeting.application.SpendingSummaryUseCase;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.TransactionId;
import dio.budgeting.domain.TransactionNotFoundException;
import dio.budgeting.domain.TransactionRepository;
import dio.budgeting.application.output.SpendingSummaryOutput;
import dio.budgeting.infrastructure.ai.VoiceTransactionAssistant;
import dio.budgeting.infrastructure.http.request.TransactionRequest;
import dio.budgeting.infrastructure.http.response.TransactionResponse;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/transactions")
public class TransactionController {
    private final PersistTransactionUseCase persistTransactionUseCase;
    private final ListTransactionsByCategoryUseCase listTransactionsByCategoryUseCase;
    private final SpendingSummaryUseCase spendingSummaryUseCase;
    private final TransactionRepository transactionRepository;
    private final VoiceTransactionAssistant voiceAssistant;
    private final MeterRegistry meterRegistry;

    public TransactionController(PersistTransactionUseCase persistTransactionUseCase,
                                 ListTransactionsByCategoryUseCase listTransactionsByCategoryUseCase,
                                 SpendingSummaryUseCase spendingSummaryUseCase,
                                 TransactionRepository transactionRepository,
                                 VoiceTransactionAssistant voiceAssistant,
                                 MeterRegistry meterRegistry) {
        this.persistTransactionUseCase = persistTransactionUseCase;
        this.listTransactionsByCategoryUseCase = listTransactionsByCategoryUseCase;
        this.spendingSummaryUseCase = spendingSummaryUseCase;
        this.transactionRepository = transactionRepository;
        this.voiceAssistant = voiceAssistant;
        this.meterRegistry = meterRegistry;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse createTransaction(@Valid @RequestBody TransactionRequest request) {
        var timer = Timer.start(meterRegistry);
        try {
            var transaction = persistTransactionUseCase.execute(request.toInput());
            return TransactionResponse.from(transaction);
        } finally {
            timer.stop(meterRegistry.timer("rest.create_transaction"));
        }
    }

    @GetMapping
    public List<TransactionResponse> listAllTransactions() {
        var timer = Timer.start(meterRegistry);
        try {
            return transactionRepository.findAll().stream().map(TransactionResponse::fromDomain).toList();
        } finally {
            timer.stop(meterRegistry.timer("rest.list_all_transactions"));
        }
    }

    @GetMapping("/{category}")
    public List<TransactionResponse> readTransactions(@PathVariable Category category) {
        var timer = Timer.start(meterRegistry);
        try {
            return listTransactionsByCategoryUseCase.execute(category).stream()
                    .map(TransactionResponse::from).toList();
        } finally {
            timer.stop(meterRegistry.timer("rest.list_by_category"));
        }
    }

    @GetMapping("/summary")
    public SpendingSummaryOutput spendingSummary(@RequestParam LocalDate startDate,
                                  @RequestParam LocalDate endDate) {
        var timer = Timer.start(meterRegistry);
        try {
            return spendingSummaryUseCase.execute(startDate, endDate);
        } finally {
            timer.stop(meterRegistry.timer("rest.spending_summary"));
        }
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTransaction(@PathVariable UUID id) {
        var transactionId = new TransactionId(id);
        var exists = transactionRepository.findById(transactionId).isPresent();
        if (!exists) {
            throw new TransactionNotFoundException(id);
        }
        transactionRepository.deleteById(transactionId);
    }

    @PostMapping(value = "/ai", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = "audio/wav")
    ResponseEntity<byte[]> processVoiceCommand(@RequestParam("file") MultipartFile file) {
        var timer = Timer.start(meterRegistry);
        try {
            byte[] audio = voiceAssistant.processAudio(file);
            meterRegistry.counter("voice.requests", "result", "success").increment();

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            ContentDisposition.attachment()
                                    .filename("response.wav")
                                    .build()
                                    .toString())
                    .body(audio);
        } finally {
            timer.stop(meterRegistry.timer("voice.request_total"));
        }
    }
}
