package sn.isi.iaservice.exception;

public class CommandeIntrouvableException extends RuntimeException {
    public CommandeIntrouvableException(Long commandeId) {
        super("Commande introuvable : id=" + commandeId);
    }
}
