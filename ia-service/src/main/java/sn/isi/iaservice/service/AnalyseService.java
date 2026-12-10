package sn.isi.iaservice.service;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import sn.isi.iaservice.client.CommandeFeignClient;
import sn.isi.iaservice.dto.AnalyseDTO;
import sn.isi.iaservice.dto.CommandeDTO;
import sn.isi.iaservice.exception.CommandeIntrouvableException;
import sn.isi.iaservice.gateway.AnalyseGateway;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnalyseService {

    private final CommandeFeignClient commandeFeignClient;
    private final AnalyseGateway analyseGateway;

    public AnalyseDTO analyser(Long commandeId) {
        log.info("Analyse de la commande id={}", commandeId);

        CommandeDTO commande;
        try {
            commande = commandeFeignClient.getCommandeById(commandeId);
        } catch (FeignException.NotFound e) {
            log.warn("Commande id={} introuvable dans commande-service", commandeId);
            throw new CommandeIntrouvableException(commandeId);
        }

        AnalyseDTO resultat = analyseGateway.analyser(commande).join();
        log.info("Analyse renvoyée pour la commande id={} : niveau={}",
                commandeId, resultat.getNiveau());
        return resultat;
    }
}