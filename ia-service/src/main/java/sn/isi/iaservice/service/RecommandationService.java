package sn.isi.iaservice.service;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import sn.isi.iaservice.client.ClientFeignClient;
import sn.isi.iaservice.client.CommandeFeignClient;
import sn.isi.iaservice.client.ProduitFeignClient;
import sn.isi.iaservice.dto.ClientDTO;
import sn.isi.iaservice.dto.CommandeDTO;
import sn.isi.iaservice.dto.ProduitDTO;
import sn.isi.iaservice.dto.RecommandationDTO;
import sn.isi.iaservice.exception.ClientIntrouvableException;
import sn.isi.iaservice.gateway.RecommandationGateway;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecommandationService {

    private final ClientFeignClient clientFeignClient;
    private final ProduitFeignClient produitFeignClient;
    private final CommandeFeignClient commandeFeignClient;
    private final RecommandationGateway recommandationGateway;

    public RecommandationDTO recommander(Long clientId) {
        log.info("Recommandation demandée pour le client id={}", clientId);

        ClientDTO client;
        try {
            client = clientFeignClient.getClientById(clientId);
        } catch (FeignException.NotFound e) {
            log.warn("Client id={} introuvable dans client-service", clientId);
            throw new ClientIntrouvableException(clientId);
        }

        List<CommandeDTO> commandes = commandeFeignClient.getCommandesByClientId(clientId);
        List<ProduitDTO> catalogue = produitFeignClient.getAllProduits();
        log.info("Données lues : {} commande(s), {} produit(s) au catalogue",
                commandes.size(), catalogue.size());

        RecommandationDTO resultat =
                recommandationGateway.recommander(clientId, client, commandes, catalogue).join();

        log.info("Recommandation renvoyée pour le client id={} : {} produit(s), source={}",
                clientId, resultat.getProduits().size(), resultat.getSource());
        return resultat;
    }
}