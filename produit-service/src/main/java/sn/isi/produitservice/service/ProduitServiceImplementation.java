package sn.isi.produitservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import sn.isi.produitservice.entity.Produit;
import sn.isi.produitservice.exception.ProduitNotFoundException;
import sn.isi.produitservice.repository.ProduitRepository;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProduitServiceImplementation implements IProduitService {

    private final ProduitRepository produitRepository;

    @Override
    @Caching(
            put   = @CachePut(value = "produits", key = "#result.id"),
            evict = @CacheEvict(value = "produits-liste", allEntries = true)
    )
    public Produit save(Produit produit) {
        log.info("Début de l'enregistrement d'un produit : {}", produit);
        try {
            Produit saved = produitRepository.save(produit);
            log.info("Produit enregistré avec succès, id={} (cache mis à jour)", saved.getId());
            return saved;
        } catch (Exception e) {
            log.error("Erreur lors de l'enregistrement du produit : {}", produit, e);
            throw e;
        }
    }

    @Override
    @Cacheable(value = "produits", key = "#id")
    public Produit findById(Long id) {
        log.info("lecture en BASE du produit id={}", id);
        Produit produit = produitRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Aucun produit trouvé avec id={}", id);
                    return new ProduitNotFoundException(id);
                });
        log.debug("Produit trouvé : {}", produit);
        return produit;
    }

    @Override
    @Cacheable(value = "produits-liste", key = "'all'")
    public List<Produit> findAll() {
        log.info("lecture en BASE de tous les produits");
        List<Produit> produits = produitRepository.findAll();
        log.info("{} produit(s) récupéré(s)", produits.size());
        return produits;
    }

    @Override
    @Caching(evict = {
            @CacheEvict(value = "produits", key = "#id"),
            @CacheEvict(value = "produits-liste", allEntries = true)
    })
    public void delete(Long id) {
        log.info("Suppression du produit id={} (cache invalidé)", id);
        produitRepository.deleteById(id);
    }
}