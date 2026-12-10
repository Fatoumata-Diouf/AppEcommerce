package sn.isi.iaservice.exception;

public class ClientIntrouvableException extends RuntimeException {
    public ClientIntrouvableException(Long clientId) {
        super("Client introuvable : id=" + clientId);
    }
}
