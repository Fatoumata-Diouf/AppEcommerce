package sn.isi.iaservice.exception;

public class ProduitIntrouvableException extends RuntimeException {
    public ProduitIntrouvableException(Long produitId) {
        super("Produit introuvable : id=" + produitId);
    }
}
