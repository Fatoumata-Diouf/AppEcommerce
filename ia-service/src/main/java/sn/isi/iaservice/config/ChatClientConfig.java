package sn.isi.iaservice.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import sn.isi.iaservice.tools.CommandeTools;

@Configuration
public class ChatClientConfig {

    @Bean
    public ChatClient chatClient(
            ChatClient.Builder builder,
            CommandeTools commandeTools) {

        return builder
                .defaultSystem("Tu es un assistant pour une boutique en ligne. "
                        + "Tu réponds toujours en français, de façon courte et factuelle. "
                        + "Lorsque l'utilisateur demande les commandes d'un client, "
                        + "utilise l'outil rechercherCommandesClient.")
                .defaultTools(commandeTools)
                .build();
    }
}