package sn.isi.iaservice.gateway;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import sn.isi.iaservice.client.CommandeFeignClient;
import sn.isi.iaservice.dto.ClientDTO;
import sn.isi.iaservice.dto.CommandeDTO;
import sn.isi.iaservice.dto.ProduitDTO;
import sn.isi.iaservice.dto.ProduitRecommandeDTO;
import sn.isi.iaservice.dto.RecommandationDTO;
import sn.isi.iaservice.dto.Source;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecommandationGatewayFallbackTest {

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private ChatClient chatClient;

    @Mock
    private CommandeFeignClient commandeFeignClient;

    private RecommandationGateway gateway;

    private final ClientDTO client = new ClientDTO(1L, "Awa Diop", "awa@test.sn");

    private final List<ProduitDTO> catalogue = List.of(
            new ProduitDTO(1L, "Savon", "Savon doux", 500.0),
            new ProduitDTO(2L, "Javel", "Javel 1L", 800.0),
            new ProduitDTO(3L, "Pates", "Pates 500g", 600.0),
            new ProduitDTO(4L, "Riz", "Riz 5kg", 4000.0));

    @BeforeEach
    void setUp() {
        gateway = new RecommandationGateway(chatClient, commandeFeignClient);
    }

    @Test
    @SuppressWarnings("unchecked")
    void quandLeLlmPlante_laReponseEstUnFallback() {
        // 1. PRÉPARER : le faux LLM lève une exception (Ollama injoignable)
        RuntimeException panne = new RuntimeException("Ollama injoignable");
        when(chatClient.prompt()
                .user(any(Consumer.class))
                .call()
                .entity(RecommandationDTO.class))
                .thenThrow(panne);

        // Le client 1 a déjà acheté le produit 1
        List<CommandeDTO> commandesDuClient = List.of(
                new CommandeDTO(10L, 1L, 1L, 2, 1000.0, null, null));

        // Toutes les commandes de la boutique : le produit 1 est le plus vendu (10),
        // puis le 2 (5), puis le 3 (2)
        when(commandeFeignClient.getAllCommandes()).thenReturn(List.of(
                new CommandeDTO(10L, 1L, 1L, 10, 5000.0, null, null),
                new CommandeDTO(11L, 2L, 2L, 5, 4000.0, null, null),
                new CommandeDTO(12L, 3L, 3L, 2, 1200.0, null, null)));

        // 2. AGIR (a) : sans proxy Resilience4j, l'erreur du LLM remonte telle quelle
        CompletableFuture<RecommandationDTO> appel =
                gateway.recommander(1L, client, commandesDuClient, catalogue);

        // 3. VÉRIFIER (a) : l'appel au LLM a bien échoué
        assertThatThrownBy(appel::join)
                .isInstanceOf(CompletionException.class)
                .hasCause(panne);

        // 2. AGIR (b) : on appelle le fallback comme le ferait Resilience4j
        RecommandationDTO resultat =
                gateway.fallback(1L, client, commandesDuClient, catalogue, panne).join();

        // 3. VÉRIFIER (b)
        assertThat(resultat.getSource()).isEqualTo(Source.FALLBACK);
        assertThat(resultat.getClientId()).isEqualTo(1L);
        assertThat(resultat.getProduits())
                .extracting(ProduitRecommandeDTO::getId)
                .containsExactly(2L, 3L, 4L);   // le produit 1, déjà acheté, est exclu
    }
}