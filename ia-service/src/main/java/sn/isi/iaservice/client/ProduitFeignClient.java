package sn.isi.iaservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import sn.isi.iaservice.dto.ProduitDTO;

import java.util.List;

@FeignClient(name = "PRODUIT-SERVICE")
public interface ProduitFeignClient {

    @GetMapping("/produits/{id}")
    ProduitDTO getProduitById(@PathVariable("id") Long id);

    @GetMapping("/produits")
    List<ProduitDTO> getAllProduits();
}
