
package sn.isi.iaservice.tools;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;
import sn.isi.iaservice.client.CommandeFeignClient;
import sn.isi.iaservice.dto.CommandeDTO;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class CommandeTools {

    private final CommandeFeignClient commandeFeignClient;

    @Tool(description = "Récupère toutes les commandes passées par un client à partir de son identifiant.")
    public List<CommandeDTO> rechercherCommandesClient(Long clientId) {

        log.info("Recherche des commandes du client id={}", clientId);

        List<CommandeDTO> commandes =
                commandeFeignClient.getCommandesByClientId(clientId);

        log.info("{} commande(s) trouvée(s) pour le client id={}",
                commandes.size(), clientId);

        return commandes;
    }
}
