package sn.isi.produitservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import sn.isi.produitservice.entity.Produit;
import sn.isi.produitservice.service.ProduitServiceImplementation;

import java.util.Arrays;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/produits")
@RequiredArgsConstructor
public class ProduitController {

    private final ProduitServiceImplementation produitServiceImplementation;

    @PostMapping
    public Produit create(@Valid @RequestBody Produit produit) {
        log.info("POST /produits - création d'un produit");
        return produitServiceImplementation.save(produit);
    }

    @GetMapping("/{id}")
    public Produit getById(@PathVariable Long id) {
        log.info("GET /produits/{} - consultation d'un produit", id);
        return produitServiceImplementation.findById(id);
    }

    @GetMapping
    public List<Produit> getAll(
            @RequestHeader(value = "X-Username", required = false) String username,
            @RequestHeader(value = "X-User-Roles", required = false) String roles) {
        log.info("GET /produits - liste des produits par user={} (roles={})", username, roles);
        return produitServiceImplementation.findAll();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Roles", required = false) String roles) {

        if (roles == null || !Arrays.asList(roles.split(",")).contains("ADMIN")) {
            log.warn("DELETE /produits/{} refusé : rôle ADMIN requis", id);
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        produitServiceImplementation.delete(id);
        log.info("DELETE /produits/{} - produit supprimé", id);
        return ResponseEntity.noContent().build();
    }
}