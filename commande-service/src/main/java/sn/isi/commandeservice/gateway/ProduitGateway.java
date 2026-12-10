package sn.isi.commandeservice.gateway;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import sn.isi.commandeservice.client.ProduitFeignClient;
import sn.isi.commandeservice.dto.ProduitDTO;
import sn.isi.commandeservice.exception.ProduitNotFoundException;
import sn.isi.commandeservice.exception.ServiceIndisponibleException;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProduitGateway {

    private final ProduitFeignClient produitFeignClient;

    @CircuitBreaker(name = "produitService", fallbackMethod = "fallback")
    @Retry(name = "produitService")
    public ProduitDTO getProduit(Long produitId) {
        log.debug("Appel au produit-service pour produitId={}", produitId);
        return produitFeignClient.getProduitById(produitId);
    }

    private ProduitDTO fallback(Long produitId, Throwable t) {
        if (t instanceof FeignException.NotFound) {
            log.warn("Produit introuvable dans produit-service : produitId={}", produitId);
            throw new ProduitNotFoundException(produitId);
        }
        log.error("Produit-service indisponible pour produitId={} : {}", produitId, t.toString());
        throw new ServiceIndisponibleException("Service produit indisponible, réessayez plus tard");
    }
}