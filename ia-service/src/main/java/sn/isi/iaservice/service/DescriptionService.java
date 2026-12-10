package sn.isi.iaservice.service;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import sn.isi.iaservice.client.ProduitFeignClient;
import sn.isi.iaservice.dto.DescriptionDTO;
import sn.isi.iaservice.dto.ProduitDTO;
import sn.isi.iaservice.exception.ProduitIntrouvableException;
import  sn.isi.iaservice.gateway.DescriptionGateway;

@Slf4j
@Service
@RequiredArgsConstructor
public class DescriptionService {

    private final ProduitFeignClient produitFeignClient;
    private final DescriptionGateway descriptionGateway;

    @Cacheable(value = "descriptions-produits", key = "#produitId")
    public DescriptionDTO generer(Long produitId) {
        log.info("Génération d'une description pour le produit id={}", produitId);

        ProduitDTO produit;
        try {
            produit = produitFeignClient.getProduitById(produitId);
        } catch (FeignException.NotFound e) {
            log.warn("Produit id={} introuvable dans produit-service", produitId);
            throw new ProduitIntrouvableException(produitId);
        }

        DescriptionDTO resultat = descriptionGateway.generer(produit).join();
        log.info("Description renvoyée pour le produit id={} (modèle={})",
                produitId, resultat.getModele());
        return resultat;
    }
}