package sn.isi.iaservice.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import sn.isi.iaservice.client.CommandeFeignClient;
import sn.isi.iaservice.dto.ClientDTO;
import sn.isi.iaservice.dto.ProduitDTO;
import sn.isi.iaservice.dto.ProduitRecommandeDTO;
import sn.isi.iaservice.dto.RecommandationDTO;
import sn.isi.iaservice.dto.Source;
import sn.isi.iaservice.gateway.RecommandationGateway;

import java.util.List;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecommandationGatewayTest {

    // Faux ChatClient : RETURNS_DEEP_STUBS permet de simuler toute la chaîne
    // chatClient.prompt().user(...).call().entity(...)
    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private ChatClient chatClient;

    @Mock
    private CommandeFeignClient commandeFeignClient;

    private RecommandationGateway gateway;

    private final ClientDTO client = new ClientDTO(1L, "Awa Diop", "awa@test.sn");

    private final List<ProduitDTO> catalogue = List.of(
            new ProduitDTO(1L, "Savon", "Savon doux", 500.0),
            new ProduitDTO(2L, "Javel", "Javel 1L", 800.0));

    @BeforeEach
    void setUp() {
        gateway = new RecommandationGateway(chatClient, commandeFeignClient);
    }

    @Test
    @SuppressWarnings("unchecked")
    void produitInexistantRenvoyeParLeLlm_estEcarte() {
        // 1. PRÉPARER : le faux LLM renvoie un produit réel (1) et un produit inventé (999)
        RecommandationDTO reponseDuLlm = new RecommandationDTO(1L, List.of(
                new ProduitRecommandeDTO(1L, "Savon", "Très bon produit"),
                new ProduitRecommandeDTO(999L, "Produit fantôme", "Inventé par le modèle")
        ), Source.LLM);

        when(chatClient.prompt()
                .user(any(Consumer.class))
                .call()
                .entity(RecommandationDTO.class))
                .thenReturn(reponseDuLlm);

        // 2. AGIR
        RecommandationDTO resultat =
                gateway.recommander(1L, client, List.of(), catalogue).join();

        // 3. VÉRIFIER
        assertThat(resultat.getProduits())
                .extracting(ProduitRecommandeDTO::getId)
                .containsExactly(1L);              // le 999 a disparu
        assertThat(resultat.getSource()).isEqualTo(Source.LLM);
        assertThat(resultat.getClientId()).isEqualTo(1L);
    }
}