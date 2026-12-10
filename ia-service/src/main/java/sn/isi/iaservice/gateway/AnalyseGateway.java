package sn.isi.iaservice.gateway;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.ollama.api.OllamaOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import sn.isi.iaservice.dto.AnalyseDTO;
import sn.isi.iaservice.dto.CommandeDTO;
import sn.isi.iaservice.dto.Niveau;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
@RequiredArgsConstructor
public class AnalyseGateway {

    // température basse (<= 0,3) pour un jugement stable
    private static final double TEMPERATURE_ANALYSE = 0.2;

    private final ChatClient chatClient;

    @Value("classpath:/prompts/analyse.st")
    private Resource analysePrompt;

    @Value("${spring.ai.ollama.chat.options.model}")
    private String modele;

    // seuil configurable pour le fallback (ia.fallback.seuil-montant dans ms-ia.yml)
    @Value("${ia.fallback.seuil-montant:100000}")
    private double seuilMontant;

    @CircuitBreaker(name = "llm", fallbackMethod = "fallback")
    @TimeLimiter(name = "llm")
    public CompletableFuture<AnalyseDTO> analyser(CommandeDTO commande) {
        return CompletableFuture.supplyAsync(() -> appelerLlm(commande));
    }

    private AnalyseDTO appelerLlm(CommandeDTO commande) {
        Map<String, Object> variables = construireVariables(commande);
        log.debug("Variables du prompt d'analyse : {}", variables);

        log.info("Appel au LLM en cours (commande id={}, température={})",
                commande.getId(), TEMPERATURE_ANALYSE);
        long debut = System.currentTimeMillis();

        AnalyseDTO reponse = chatClient.prompt()
                .options(OllamaOptions.builder()
                        .model(modele)
                        .temperature(TEMPERATURE_ANALYSE)
                        .build())
                .user(u -> u.text(analysePrompt).params(variables))
                .call()
                .entity(AnalyseDTO.class);

        log.info("Réponse du LLM reçue en {} ms, niveau={}",
                System.currentTimeMillis() - debut,
                reponse != null ? reponse.getNiveau() : null);

        if (reponse == null || reponse.getNiveau() == null) {
            throw new IllegalStateException("Réponse invalide du modèle");
        }

        // commandeId est fixé par NOTRE code, pas par le modèle
        reponse.setCommandeId(commande.getId());
        return reponse;
    }

    // Fallback sans IA : mêmes paramètres + la cause de l'échec, même type de retour
    private CompletableFuture<AnalyseDTO> fallback(CommandeDTO commande, Throwable t) {
        log.warn("FALLBACK analyse (commande id={}) : {}", commande.getId(), t.toString());

        Double montant = commande.getMontant();
        Niveau niveau;
        String justification;

        if (montant > seuilMontant) {
            niveau = Niveau.ELEVE;
            justification = "Montant " + montant + " supérieur au seuil de " + seuilMontant
                    + " (règle automatique, LLM indisponible).";
        } else {
            niveau = Niveau.FAIBLE;
            justification = "Montant sous le seuil et cohérent (règle automatique, LLM indisponible).";
        }

        return CompletableFuture.completedFuture(
                new AnalyseDTO(commande.getId(), niveau, justification));
    }

    private boolean incoherent(CommandeDTO c) {
        if (c.getProduit() == null || c.getProduit().getPrix() == null
                || c.getQuantite() == null || c.getMontant() == null) {
            return false;
        }
        double attendu = c.getProduit().getPrix() * c.getQuantite();
        return Math.abs(attendu - c.getMontant()) > 0.01;
    }

    private Map<String, Object> construireVariables(CommandeDTO c) {
        double prix = (c.getProduit() != null && c.getProduit().getPrix() != null)
                ? c.getProduit().getPrix() : 0.0;
        int quantite = (c.getQuantite() != null) ? c.getQuantite() : 0;
        double montantAttendu = prix * quantite;

        String commande = "id=" + c.getId()
                + ", quantité=" + c.getQuantite()
                + ", montant enregistré=" + c.getMontant();

        String client = (c.getClient() != null)
                ? "id=" + c.getClient().getId() + ", nom=" + c.getClient().getPrenomNom()
                : "inconnu";

        String produit = (c.getProduit() != null)
                ? c.getProduit().getNom() + " (prix unitaire=" + c.getProduit().getPrix() + ")"
                : "inconnu";

        return Map.of(
                "commande", commande,
                "client", client,
                "produit", produit,
                "montantAttendu", String.valueOf(montantAttendu)
        );
    }
}
