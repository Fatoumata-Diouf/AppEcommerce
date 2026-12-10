
package sn.isi.iaservice.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import sn.isi.iaservice.dto.ChatResponseDTO;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatClient chatClient;
    private final MeterRegistry meterRegistry;

    public ChatResponseDTO discuter(String message) {

        Timer.Sample sample = Timer.start(meterRegistry);

        Counter.builder("ia.chat.requests")
                .description("Nombre de conversations avec l'IA")
                .register(meterRegistry)
                .increment();

        try {
            ChatResponse chatResponse = chatClient.prompt()
                    .user(message)
                    .call()
                    .chatResponse();

            String reponse = chatResponse.getResult()
                    .getOutput()
                    .getText();

            // Récupération du nombre de tokens utilisés
            if (chatResponse.getMetadata() != null
                    && chatResponse.getMetadata().getUsage() != null) {

                Integer tokens = chatResponse.getMetadata()
                        .getUsage()
                        .getTotalTokens();

                if (tokens != null) {
                    Counter.builder("ia.chat.tokens")
                            .description("Nombre total de tokens utilisés")
                            .register(meterRegistry)
                            .increment(tokens);
                }
            }

            return new ChatResponseDTO(reponse);

        } finally {
            sample.stop(
                    Timer.builder("ia.chat.duration")
                            .description("Durée des conversations avec l'IA")
                            .register(meterRegistry)
            );
        }
    }
}
