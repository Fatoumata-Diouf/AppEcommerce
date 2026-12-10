package sn.isi.gatewayservice;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return ReactiveSecurityContextHolder.getContext()
                .map(ctx -> ctx.getAuthentication())
                .filter(auth -> auth instanceof JwtAuthenticationToken)
                .cast(JwtAuthenticationToken.class)
                .map(jwtAuth -> {
                    Jwt jwt = jwtAuth.getToken();

                    String userId = jwt.getSubject();
                    String username = jwt.getClaimAsString("preferred_username");
                    String email = jwt.getClaimAsString("email");
                    String roles = extractRoles(jwt.getClaim("realm_access"));

                    ServerHttpRequest mutated = exchange.getRequest().mutate()
                            .headers(h -> {
                                // on efface d'abord, pour qu'un client ne puisse pas falsifier ces en-tetes
                                h.remove("X-User-Id");
                                h.remove("X-Username");
                                h.remove("X-User-Email");
                                h.remove("X-User-Roles");
                                h.set("X-User-Id", userId);
                                h.set("X-Username", username);
                                if (email != null) h.set("X-User-Email", email);
                                h.set("X-User-Roles", roles);
                            })
                            .build();
                    return exchange.mutate().request(mutated).build();
                })
                .defaultIfEmpty(exchange)
                .flatMap(chain::filter);
    }

    @SuppressWarnings("unchecked")
    private String extractRoles(Map<String, Object> realmAccess) {
        if (realmAccess == null || realmAccess.get("roles") == null) {
            return "";
        }
        return String.join(",", (List<String>) realmAccess.get("roles"));
    }

    @Override
    public int getOrder() {
        return 10;
    }
}
