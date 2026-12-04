package dio.budgeting.infrastructure.ai;

import dio.budgeting.application.ListAllTransactionsUseCase;
import dio.budgeting.application.ListTransactionsByCategoryUseCase;
import dio.budgeting.application.PersistTransactionUseCase;
import dio.budgeting.application.SpendingSummaryUseCase;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.ai.audio.tts.TextToSpeechModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.Charset;

@Service
public class VoiceTransactionAssistant {
    private static final Logger log = LoggerFactory.getLogger(VoiceTransactionAssistant.class);

    private static final String FALLBACK_MESSAGE =
            "Desculpe, não consegui processar seu comando. Tente novamente ou fale de forma mais simples.";

    private final TranscriptionModel transcriptionModel;
    private final ChatClient chatClient;
    private final TextToSpeechModel textToSpeechModel;
    private final MeterRegistry meterRegistry;

    public VoiceTransactionAssistant(TranscriptionModel transcriptionModel,
                                     @Value("classpath:prompts/system-message.st") Resource systemPrompt,
                                     ChatClient.Builder chatClientBuilder,
                                     TextToSpeechModel textToSpeechModel,
                                     MeterRegistry meterRegistry,
                                     PersistTransactionUseCase persistTransactionUseCase,
                                     ListTransactionsByCategoryUseCase listTransactionsByCategoryUseCase,
                                     ListAllTransactionsUseCase listAllTransactionsUseCase,
                                     SpendingSummaryUseCase spendingSummaryUseCase) throws IOException {
        this.transcriptionModel = transcriptionModel;
        this.chatClient = chatClientBuilder
                .defaultSystem(systemPrompt.getContentAsString(Charset.defaultCharset()))
                .defaultTools(persistTransactionUseCase, listTransactionsByCategoryUseCase,
                        listAllTransactionsUseCase, spendingSummaryUseCase)
                .build();
        this.textToSpeechModel = textToSpeechModel;
        this.meterRegistry = meterRegistry;
    }

    public byte[] processAudio(MultipartFile file) {
        var transcriptionTimer = Timer.start(meterRegistry);
        String userMessage;
        try {
            userMessage = transcriptionModel.transcribe(file.getResource());
        } catch (Exception e) {
            log.warn("Falha na transcrição do áudio, usando resposta de fallback", e);
            meterRegistry.counter("voice.transcription.errors").increment();
            userMessage = null;
        } finally {
            transcriptionTimer.stop(meterRegistry.timer("voice.transcription"));
        }
        log.info("Áudio transcrito: {}", userMessage);

        var chatTimer = Timer.start(meterRegistry);
        String result;
        try {
            if (userMessage == null) {
                result = FALLBACK_MESSAGE;
                meterRegistry.counter("voice.chat.errors").increment();
            } else {
                result = chatClient.prompt().user(userMessage).call().content();
            }
        } catch (Exception e) {
            log.warn("Falha ao processar comando com IA, usando resposta de fallback", e);
            result = FALLBACK_MESSAGE;
            meterRegistry.counter("voice.chat.errors").increment();
        } finally {
            chatTimer.stop(meterRegistry.timer("voice.chat"));
        }
        log.info("Resposta da IA: {}", result);

        var ttsTimer = Timer.start(meterRegistry);
        try {
            return textToSpeechModel.call(result);
        } catch (Exception e) {
            log.error("Falha ao gerar áudio da resposta", e);
            meterRegistry.counter("voice.tts.errors").increment();
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                    "Serviço de síntese de voz indisponível no momento.");
        } finally {
            ttsTimer.stop(meterRegistry.timer("voice.tts"));
        }
    }
}
