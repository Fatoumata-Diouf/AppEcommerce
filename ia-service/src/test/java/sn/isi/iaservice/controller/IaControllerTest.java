package sn.isi.iaservice.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import sn.isi.iaservice.dto.ProduitRecommandeDTO;
import sn.isi.iaservice.dto.RecommandationDTO;
import sn.isi.iaservice.dto.Source;
import sn.isi.iaservice.exception.ClientIntrouvableException;
import sn.isi.iaservice.exception.GlobalExceptionHandler;
import sn.isi.iaservice.service.AnalyseService;
import sn.isi.iaservice.service.DescriptionService;
import sn.isi.iaservice.service.RecommandationService;
import sn.isi.iaservice.service.ChatService;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// On charge SEULEMENT le controller et le handler d'erreurs,
// pas la classe principale (qui active Feign, Eureka...)
@WebMvcTest
@ContextConfiguration(classes = {IaController.class, GlobalExceptionHandler.class})
class IaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    // Faux services : le controller en a besoin pour être construit
    @MockitoBean
    private RecommandationService recommandationService;

    @MockitoBean
    private DescriptionService descriptionService;

    @MockitoBean
    private AnalyseService analyseService;

    @MockitoBean
    private ChatService chatService;

    @Test
    void clientExistant_renvoie200() throws Exception {
        // PRÉPARER
        RecommandationDTO reponse = new RecommandationDTO(1L, List.of(
                new ProduitRecommandeDTO(2L, "Javel", "Complète vos achats")
        ), Source.LLM);
        when(recommandationService.recommander(1L)).thenReturn(reponse);

        // AGIR + VÉRIFIER
        mockMvc.perform(get("/ia/recommandations/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clientId").value(1))
                .andExpect(jsonPath("$.source").value("LLM"))
                .andExpect(jsonPath("$.produits[0].id").value(2))
                .andExpect(jsonPath("$.produits[0].nom").value("Javel"));
    }

    @Test
    void clientInconnu_renvoie404() throws Exception {
        // PRÉPARER : le service signale que le client n'existe pas
        when(recommandationService.recommander(99L))
                .thenThrow(new ClientIntrouvableException(99L));

        // AGIR + VÉRIFIER
        mockMvc.perform(get("/ia/recommandations/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erreur").value("Client introuvable : id=99"));
    }
}