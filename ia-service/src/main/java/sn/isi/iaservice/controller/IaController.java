package sn.isi.iaservice.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.web.bind.annotation.*;
import sn.isi.iaservice.dto.AnalyseDTO;
import sn.isi.iaservice.dto.DescriptionDTO;
import sn.isi.iaservice.dto.RecommandationDTO;
import sn.isi.iaservice.service.AnalyseService;
import sn.isi.iaservice.service.DescriptionService;
import sn.isi.iaservice.service.RecommandationService;
import sn.isi.iaservice.dto.ChatRequestDTO;
import sn.isi.iaservice.dto.ChatResponseDTO;
import sn.isi.iaservice.service.ChatService;

@Slf4j
@RestController
@RequestMapping("/ia")
@RequiredArgsConstructor
public class IaController {

    private final RecommandationService recommandationService;
    private final DescriptionService descriptionService;
    private final AnalyseService analyseService;
    private final ChatService chatService;

    @GetMapping("/recommandations/{clientId}")
    public RecommandationDTO recommander(@PathVariable Long clientId) {
        log.info("GET /ia/recommandations/{} - demande de recommandation", clientId);
        RecommandationDTO reponse = recommandationService.recommander(clientId);
        log.info("GET /ia/recommandations/{} - réponse : {} produit(s), source={}",
                clientId, reponse.getProduits().size(), reponse.getSource());
        return reponse;
    }

    @PostMapping("/produits/{id}/description")
    public DescriptionDTO decrire(@PathVariable Long id) {
        log.info("POST /ia/produits/{}/description - demande de description", id);
        DescriptionDTO reponse = descriptionService.generer(id);
        log.info("POST /ia/produits/{}/description - réponse : {} caractère(s)",
                id, reponse.getTexte().length());
        return reponse;
    }

    @GetMapping("/commandes/{id}/analyse")
    public AnalyseDTO analyser(@PathVariable Long id) {
        log.info("GET /ia/commandes/{}/analyse - demande d'analyse", id);
        AnalyseDTO reponse = analyseService.analyser(id);
        log.info("GET /ia/commandes/{}/analyse - réponse : niveau={}", id, reponse.getNiveau());
        return reponse;
    }


    @PostMapping("/chat")
    public ChatResponseDTO discuter(@RequestBody ChatRequestDTO request) {

        log.info("POST /ia/chat - question reçue : {}", request.getMessage());

        ChatResponseDTO reponse = chatService.discuter(request.getMessage());

        log.info("POST /ia/chat - réponse générée");

        return reponse;
    }

}