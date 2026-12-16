package net.ent.etnc.smartshop.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Configuration CORS (hors kit, voir CHOIX.md).
 * Par défaut, un navigateur interdit à une page de lire la réponse d'un serveur d'une autre origine.
 * Le front (port 5173) et le back (port 8080) ont deux origines différentes : le back doit donc autoriser le front.
 * Spring Security trouve ce bean tout seul : SecurityConfig n'a pas besoin d'être modifié pour le CORS.
 */
@Configuration
public class CorsConfig {

    /** Adresse du front React lancé par Vite en développement. */
    private static final String ORIGINE_FRONT = "http://localhost:5173";

    /**
     * @return règles CORS appliquées à toutes les routes de l'API
     */
    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration regles = new CorsConfiguration();
        // une seule origine autorisée, jamais "*"
        regles.setAllowedOrigins(List.of(ORIGINE_FRONT));
        regles.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
        // Authorization : le jeton ; Content-Type : le JSON
        regles.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE));
        // le login renvoie aussi le jeton dans cet en-tête : le front a le droit de le lire
        regles.setExposedHeaders(List.of(HttpHeaders.AUTHORIZATION));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", regles);
        return source;
    }
}
