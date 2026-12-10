package sn.isi.iaservice.gateway;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import sn.isi.iaservice.client.CommandeFeignClient;
import sn.isi.iaservice.dto.ClientDTO;
import sn.isi.iaservice.dto.CommandeDTO;
import sn.isi.iaservice.dto.ProduitDTO;
import sn.isi.iaservice.dto.ProduitRecommandeDTO;
import sn.isi.iaservice.dto.RecommandationDTO;
import sn.isi.iaservice.dto.Source;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class RecommandationGateway {

    private static final int NB_RECOMMANDATIONS = 3;

    private final ChatClient chatClient;
    private final CommandeFeignClient commandeFeignClient;

    @Value("classpath:/prompts/recommandation.st")
    private Resource recommandationPrompt;

    @CircuitBreaker(name = "llm", fallbackMethod = "fallback")
    @TimeLimiter(name = "llm")
    public CompletableFuture<RecommandationDTO> recommander(Long clientId,
                                                            ClientDTO client,
                                                            List<CommandeDTO> commandesClient,
                                                            List<ProduitDTO> catalogue) {
        return CompletableFuture.supplyAsync(
                () -> appelerLlm(clientId, client, commandesClient, catalogue));
    }

    // ---------- Appel au LLM ----------

    private RecommandationDTO appelerLlm(Long clientId,
                                         ClientDTO client,
                                         List<CommandeDTO> commandesClient,
                                         List<ProduitDTO> catalogue) {

        Map<Long, ProduitDTO> produitsParId = indexer(catalogue);
        Map<String, Object> variables = construireVariables(client, commandesClient, catalogue, produitsParId);
        log.debug("Variables du prompt de recommandation : {}", variables);

        log.info("Appel au LLM en cours (client id={})", clientId);
        long debut = System.currentTimeMillis();

        RecommandationDTO reponse = chatClient.prompt()
                .user(u -> u.text(recommandationPrompt).params(variables))
                .call()
                .entity(RecommandationDTO.class);

        log.info("Réponse du LLM reçue en {} ms", System.currentTimeMillis() - debut);

        List<ProduitRecommandeDTO> propositions =
                (reponse != null && reponse.getProduits() != null)
                        ? reponse.getProduits()
                        : List.of();

        // Filtre anti-hallucination
        List<ProduitRecommandeDTO> valides = filtrerProduitsExistants(propositions, produitsParId);
        log.info("Recommandation LLM : {} produit(s) valide(s) sur {} proposé(s)",
                valides.size(), propositions.size());

        // Si le modèle n'a rien donné d'exploitable, on bascule sur le fallback
        if (valides.isEmpty()) {
            throw new IllegalStateException("Aucun produit valide dans la réponse du modèle");
        }

        // clientId et source sont fixés par NOTRE code, pas par le modèle
        return new RecommandationDTO(clientId, valides, Source.LLM);
    }

    private List<ProduitRecommandeDTO> filtrerProduitsExistants(
            List<ProduitRecommandeDTO> propositions,
            Map<Long, ProduitDTO> produitsParId) {

        List<ProduitRecommandeDTO> valides = new ArrayList<>();
        Set<Long> dejaVus = new HashSet<>();

        for (ProduitRecommandeDTO proposition : propositions) {
            Long id = proposition.getId();
            ProduitDTO reel = (id == null) ? null : produitsParId.get(id);

            if (reel == null) {
                log.warn("Produit écarté (inexistant dans MS-Produit) : {}", proposition);
                continue;
            }
            if (!dejaVus.add(id)) {
                log.debug("Doublon ignoré : produit id={}", id);
                continue;
            }
            proposition.setNom(reel.getNom()); // on remet le vrai nom du catalogue
            valides.add(proposition);

            if (valides.size() == NB_RECOMMANDATIONS) {
                break;
            }
        }
        return valides;
    }

    // ---------- Fallback sans IA ----------

    // mêmes paramètres que la méthode protégée + la cause de l'échec, même type de retour
    CompletableFuture<RecommandationDTO> fallback(Long clientId,
                                                          ClientDTO client,
                                                          List<CommandeDTO> commandesClient,
                                                          List<ProduitDTO> catalogue,
                                                          Throwable t) {
        log.warn("FALLBACK recommandation (client id={}) : {}", clientId, t.toString());

        Set<Long> dejaAchetes = commandesClient.stream()
                .map(CommandeDTO::getProduitId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, ProduitDTO> produitsParId = indexer(catalogue);
        Map<Long, Long> quantitesParProduit = compterQuantitesCommandees();

        List<ProduitRecommandeDTO> resultat = new ArrayList<>();

        // 1. Les plus commandés, hors produits déjà achetés par ce client
        quantitesParProduit.entrySet().stream()
                .filter(e -> produitsParId.containsKey(e.getKey()))
                .filter(e -> !dejaAchetes.contains(e.getKey()))
                .sorted(Map.Entry.<Long, Long>comparingByValue().reversed())
                .limit(NB_RECOMMANDATIONS)
                .forEach(e -> {
                    ProduitDTO p = produitsParId.get(e.getKey());
                    resultat.add(new ProduitRecommandeDTO(p.getId(), p.getNom(),
                            "Parmi les produits les plus commandés (" + e.getValue() + " unité(s))"));
                });

        // 2. Complément avec le catalogue si on n'a pas atteint 3 produits
        for (ProduitDTO p : catalogue) {
            if (resultat.size() >= NB_RECOMMANDATIONS) {
                break;
            }
            boolean dejaPresent = resultat.stream().anyMatch(r -> Objects.equals(r.getId(), p.getId()));
            if (!dejaAchetes.contains(p.getId()) && !dejaPresent) {
                resultat.add(new ProduitRecommandeDTO(p.getId(), p.getNom(),
                        "Produit disponible au catalogue"));
            }
        }

        log.info("Fallback recommandation : {} produit(s) proposé(s) au client id={}",
                resultat.size(), clientId);
        return CompletableFuture.completedFuture(
                new RecommandationDTO(clientId, resultat, Source.FALLBACK));
    }

    // Additionne les quantités commandées par produit, sur toutes les commandes
    private Map<Long, Long> compterQuantitesCommandees() {
        try {
            return commandeFeignClient.getAllCommandes().stream()
                    .filter(c -> c.getProduitId() != null)
                    .collect(Collectors.groupingBy(
                            CommandeDTO::getProduitId,
                            Collectors.summingLong(c -> c.getQuantite() != null ? c.getQuantite() : 1)));
        } catch (Exception e) {
            log.warn("Fallback : lecture de toutes les commandes impossible ({}), pas de classement",
                    e.toString());
            return Map.of();
        }
    }

    // ---------- Préparation du prompt ----------

    private Map<Long, ProduitDTO> indexer(List<ProduitDTO> catalogue) {
        // (a, b) -> a : en cas d'id en double, on garde le premier au lieu de planter
        return catalogue.stream()
                .collect(Collectors.toMap(ProduitDTO::getId, Function.identity(), (a, b) -> a));
    }

    private Map<String, Object> construireVariables(ClientDTO client,
                                                    List<CommandeDTO> commandes,
                                                    List<ProduitDTO> catalogue,
                                                    Map<Long, ProduitDTO> produitsParId) {
        return Map.of(
                "client", "id=" + client.getId() + ", nom=" + client.getPrenomNom(),
                "historique", formaterHistorique(commandes, produitsParId),
                "catalogue", formaterCatalogue(catalogue)
        );
    }

    private String formaterHistorique(List<CommandeDTO> commandes,
                                      Map<Long, ProduitDTO> produitsParId) {
        if (commandes.isEmpty()) {
            return "Aucune commande pour le moment.";
        }
        return commandes.stream()
                .map(c -> {
                    ProduitDTO p = produitsParId.get(c.getProduitId());
                    String nom = (p != null) ? p.getNom() : "produit inconnu";
                    return "- produit id=" + c.getProduitId() + " (" + nom + "), quantité "
                            + c.getQuantite();
                })
                .collect(Collectors.joining("\n"));
    }

    private String formaterCatalogue(List<ProduitDTO> catalogue) {
        return catalogue.stream()
                .map(p -> "- id=" + p.getId() + " | " + p.getNom()
                        + " | prix=" + p.getPrix() + " | " + p.getDescription())
                .collect(Collectors.joining("\n"));
    }
}