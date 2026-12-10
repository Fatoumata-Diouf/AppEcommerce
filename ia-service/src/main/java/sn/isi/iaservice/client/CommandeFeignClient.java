package sn.isi.iaservice.client;


import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import sn.isi.iaservice.dto.CommandeDTO;

import java.util.List;

@FeignClient(name = "COMMANDE-SERVICE")
public interface CommandeFeignClient {

    @GetMapping("/commandes/{id}")
    CommandeDTO getCommandeById(@PathVariable("id") Long id);

    @GetMapping("/commandes/client/{clientId}")
    List<CommandeDTO> getCommandesByClientId(@PathVariable("clientId") Long clientId);

    @GetMapping("/commandes")
    List<CommandeDTO> getAllCommandes();
}
