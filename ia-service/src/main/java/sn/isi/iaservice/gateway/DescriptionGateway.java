package sn.isi.iaservice.gateway;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import sn.isi.iaservice.dto.DescriptionDTO;
import sn.isi.iaservice.dto.ProduitDTO;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
@RequiredArgsConstructor
public class DescriptionGateway {

    private static final int MAX_MOTS = 80;

    private final ChatClient chatClient;

    @Value("classpath:/prompts/description.st")
    private Resource descriptionPrompt;

    @Value("${spring.ai.ollama.chat.options.model}")
    private String modele;

    @CircuitBreaker(name = "llm", fallbackMethod = "fallback")
    @TimeLimiter(name = "llm")
    public CompletableFuture<DescriptionDTO> generer(ProduitDTO produit) {
        return CompletableFuture.supplyAsync(() -> appelerLlm(produit));
    }

    private DescriptionDTO appelerLlm(ProduitDTO produit) {
        Map<String, Object> variables = Map.of(
                "nom", String.valueOf(produit.getNom()),
                "prix", String.valueOf(produit.getPrix()),
                "description", produit.getDescription() != null
                        ? produit.getDescription() : "non renseignée"
        );

        log.info("Appel au LLM en cours (produit id={}, modèle={})", produit.getId(), modele);
        long debut = System.currentTimeMillis();

        String texte = chatClient.prompt()
                .user(u -> u.text(descriptionPrompt).params(variables))
                .call()
                .content();

        log.info("Réponse du LLM reçue en {} ms", System.currentTimeMillis() - debut);

        if (texte == null || texte.isBlank()) {
            throw new IllegalStateException("Réponse vide du modèle");
        }
        return new DescriptionDTO(produit.getId(), limiterMots(texte, MAX_MOTS), modele);
    }

    // Fallback sans IA : même paramètres + la cause de l'échec, même type de retour
    private CompletableFuture<DescriptionDTO> fallback(ProduitDTO produit, Throwable t) {
        log.warn("FALLBACK description (produit id={}) : {}", produit.getId(), t.toString());
        String texte = "Découvrez " + produit.getNom() + ", au prix de " + produit.getPrix()
                + ". Un produit de notre catalogue, disponible dès maintenant.";
        return CompletableFuture.completedFuture(
                new DescriptionDTO(produit.getId(), texte, "FALLBACK"));
    }

    private String limiterMots(String texte, int max) {
        String[] mots = texte.trim().split("\\s+");
        if (mots.length <= max) {
            return texte.trim();
        }
        log.warn("Texte du modèle trop long ({} mots), tronqué à {}", mots.length, max);
        return String.join(" ", Arrays.copyOfRange(mots, 0, max)) + "…";
    }
}
