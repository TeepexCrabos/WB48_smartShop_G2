package net.ent.etnc.smartshop;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Règle de l'équipe : toutes les routes de l'API finissent par un « / ».
 * L'adresse sans « / » marche aussi, comme dans le kit. En cas d'échec, le message donne la route à corriger :
 * écrire {@code @GetMapping({"/pieces", "/pieces/"})}.
 */
@SpringBootTest
class RoutesTests {

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping routes;

    @Test
    void toutesLesRoutesAcceptentLeSlashFinal() {
        List<Set<String>> routesApi = routes.getHandlerMethods().keySet().stream()
                .map(info -> info.getPatternValues())
                .filter(adresses -> adresses.stream().anyMatch(a -> a.startsWith("/api")))
                .toList();

        assertThat(routesApi).isNotEmpty()
                .allSatisfy(adresses -> assertThat(adresses).anyMatch(a -> a.endsWith("/")));
    }
}
