package sn.isi.commandeservice.gateway;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import sn.isi.commandeservice.client.ClientFeignClient;
import sn.isi.commandeservice.dto.ClientDTO;
import sn.isi.commandeservice.exception.ClientNotFoundException;
import sn.isi.commandeservice.exception.ServiceIndisponibleException;

@Slf4j
@Component
@RequiredArgsConstructor
public class ClientGateway {

    private final ClientFeignClient clientFeignClient;

    @CircuitBreaker(name = "clientService", fallbackMethod = "fallback")
    @Retry(name = "clientService")
    public ClientDTO getClient(Long clientId) {
        log.debug("Appel au client-service pour clientId={}", clientId);
        return clientFeignClient.getClientById(clientId);
    }

    private ClientDTO fallback(Long clientId, Throwable t) {
        if (t instanceof FeignException.NotFound) {
            log.warn("Client introuvable dans client-service : clientId={}", clientId);
            throw new ClientNotFoundException(clientId);
        }
        log.error("Client-service indisponible pour clientId={} : {}", clientId, t.toString());
        throw new ServiceIndisponibleException("Service client indisponible, réessayez plus tard");
    }
}