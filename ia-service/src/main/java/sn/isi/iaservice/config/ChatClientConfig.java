package sn.isi.iaservice.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatClientConfig {

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder) {
        return builder
                .defaultSystem("Tu es un assistant pour une boutique en ligne. "
                        + "Tu réponds toujours en français, de façon courte et factuelle.")
                .build();
    }
}
