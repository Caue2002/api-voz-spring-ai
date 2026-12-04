package dio.budgeting;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.ai.audio.tts.TextToSpeechModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.file.Files;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "GEMINI_API_KEY", matches = ".+")
class GoogleGenAiIT {

    @Autowired
    ChatClient.Builder chatClientBuilder;

    @Autowired
    TranscriptionModel transcriptionModel;

    @Autowired
    TextToSpeechModel textToSpeechModel;

    @Test
    void should_chatWithGemini() {
        var chatClient = chatClientBuilder.defaultSystem("Você é um matemático").build();

        var response = chatClient.prompt("Some 10 mais 20. Responda apenas o número.").call().content();

        assertThat(response).contains("30");
    }

    @Test
    void should_transcribeAudio() {
        var audio = new ClassPathResource("audio/recording-1.m4a");

        var transcription = transcriptionModel.transcribe(audio);

        assertThat(transcription).isNotBlank();
    }

    @Test
    void should_generateSpeech() throws IOException {
        var audio = textToSpeechModel.call("Olá, seu gasto foi registrado com sucesso.");

        assertThat(audio).hasSizeGreaterThan(1024);

        var tempFile = Files.createTempFile("AUDIO_", ".wav");
        Files.write(tempFile, audio);
        System.out.println(tempFile.toAbsolutePath());
    }
}
