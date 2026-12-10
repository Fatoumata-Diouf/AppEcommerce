package sn.isi.iaservice.exception;

import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Map;
import java.util.concurrent.CompletionException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // ---------- 404 : ressource inconnue (erreur de l'appelant) ----------

    @ExceptionHandler(ClientIntrouvableException.class)
    public ResponseEntity<Map<String, String>> clientIntrouvable(ClientIntrouvableException e) {
        log.warn("404 - {}", e.getMessage());
        return reponse(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(ProduitIntrouvableException.class)
    public ResponseEntity<Map<String, String>> produitIntrouvable(ProduitIntrouvableException e) {
        log.warn("404 - {}", e.getMessage());
        return reponse(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(CommandeIntrouvableException.class)
    public ResponseEntity<Map<String, String>> commandeIntrouvable(CommandeIntrouvableException e) {
        log.warn("404 - {}", e.getMessage());
        return reponse(HttpStatus.NOT_FOUND, e.getMessage());
    }

    // ---------- 400 : id mal formé ----------

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> parametreInvalide(MethodArgumentTypeMismatchException e) {
        log.warn("400 - paramètre invalide : {}", e.getName());
        return reponse(HttpStatus.BAD_REQUEST, "Paramètre invalide : " + e.getName());
    }

    // ---------- Panne d'un service métier (Feign) ----------

    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Map<String, String>> appelInterServicesEnEchec(FeignException e) {
        log.error("Appel inter-services en échec (status={}) : {}", e.status(), e.getMessage());
        if (e.status() == 404) {
            return reponse(HttpStatus.NOT_FOUND, "Ressource introuvable");
        }
        return reponse(HttpStatus.SERVICE_UNAVAILABLE,
                "Un service métier est indisponible, réessayez plus tard");
    }



    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> imprevue(Exception e) {
        // Les erreurs HTTP standard de Spring (404 route inconnue, 405...) gardent leur code
        if (e instanceof ErrorResponse standard) {
            return reponse(HttpStatus.valueOf(standard.getStatusCode().value()),
                    "Requête non valide");
        }
        // .join() enveloppe l'erreur réelle dans une CompletionException
        Throwable cause = (e instanceof CompletionException && e.getCause() != null)
                ? e.getCause() : e;
        log.error("Erreur imprévue : {}", cause.toString(), cause);
        return reponse(HttpStatus.SERVICE_UNAVAILABLE,
                "Service temporairement indisponible, réessayez plus tard");
    }

    private ResponseEntity<Map<String, String>> reponse(HttpStatus statut, String message) {
        return ResponseEntity.status(statut).body(Map.of("erreur", message));
    }
}