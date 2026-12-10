package sn.isi.commandeservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import sn.isi.commandeservice.dto.ClientDTO;
import sn.isi.commandeservice.dto.CommandeDTO;
import sn.isi.commandeservice.dto.ProduitDTO;
import sn.isi.commandeservice.entity.Commande;
import sn.isi.commandeservice.exception.CommandeNotFoundException;
import sn.isi.commandeservice.gateway.ClientGateway;
import sn.isi.commandeservice.gateway.ProduitGateway;
import sn.isi.commandeservice.repository.CommandeRepository;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CommandeServiceImplementation implements ICommandeService {

    private final CommandeRepository commandeRepository;
    private final ClientGateway clientGateway;
    private final ProduitGateway produitGateway;

    @Override
    public Commande save(Commande commande) {
        log.info("Début de création d'une commande : clientId={}, produitId={}, quantite={}",
                commande.getClientId(), commande.getProduitId(), commande.getQuantite());

        ClientDTO client = clientGateway.getClient(commande.getClientId());
        ProduitDTO produit = produitGateway.getProduit(commande.getProduitId());

        commande.setMontant(produit.getPrix() * commande.getQuantite());
        log.debug("Montant calculé : {} ({} x {})",
                commande.getMontant(), produit.getPrix(), commande.getQuantite());

        Commande saved = commandeRepository.save(commande);
        log.info("Commande enregistrée avec succès : id={}, montant={}", saved.getId(), saved.getMontant());
        return saved;
    }

    @Override
    @Cacheable(value = "commandes", key = "#id")
    public CommandeDTO findById(Long id) {
        log.info("lecture en BASE de la commande id={} (appel client + produit)", id);

        Commande commande = commandeRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Aucune commande trouvée avec id={}", id);
                    return new CommandeNotFoundException(id);
                });

        ClientDTO client = clientGateway.getClient(commande.getClientId());
        ProduitDTO produit = produitGateway.getProduit(commande.getProduitId());

        log.info("Commande id={} reconstituée avec ses informations client et produit", id);

        return new CommandeDTO(
                commande.getId(),
                commande.getClientId(),
                commande.getProduitId(),
                commande.getQuantite(),
                commande.getMontant(),
                client,
                produit
        );
    }

    @Override
    public List<Commande> findAll() {
        log.info("Récupération de toutes les commandes");
        List<Commande> commandes = commandeRepository.findAll();
        log.info("{} commande(s) récupérée(s)", commandes.size());
        return commandes;
    }

    @Override
    public List<Commande> findByClientId(Long clientId) {
        log.info("Récupération de l'historique des commandes du client id={}", clientId);
        List<Commande> commandes = commandeRepository.findByClientId(clientId);
        log.info("{} commande(s) trouvée(s) pour le client id={}", commandes.size(), clientId);
        return commandes;
    }
}