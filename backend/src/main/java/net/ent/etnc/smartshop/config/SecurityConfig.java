package net.ent.etnc.smartshop.config;

import net.ent.etnc.smartshop.models.entities.references.Role;
import net.ent.etnc.smartshop.security.JwtAuthenticationFilter;
import net.ent.etnc.smartshop.security.JwtProperties;
import net.ent.etnc.smartshop.security.JwtService;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.expression.method.DefaultMethodSecurityExpressionHandler;
import org.springframework.security.access.expression.method.MethodSecurityExpressionHandler;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.annotation.AnnotationTemplateExpressionDefaults;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Configuration de Spring Security (cours v5) : API sans etat protegee par un jeton JWT.
 * Seul POST /api/auth/login est public ; ailleurs il faut un jeton valide (sinon 401),
 * et le role minimum de chaque endpoint est donne par RoleRequis (sinon 403).
 * Dependances : abreviation depsec dans le pom ; cle et duree du jeton : ymljwt dans application.yaml.
 */
@Configuration
@EnableMethodSecurity
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {

    /**
     * Permet a RoleRequis(Role.X) de servir de PreAuthorize("hasRole('X')") :
     * le {value} de l'annotation est remplace par le nom du role.
     *
     * @return reglage des modeles d'expression
     */
    @Bean
    static AnnotationTemplateExpressionDefaults annotationTemplateExpressionDefaults() {
        return new AnnotationTemplateExpressionDefaults();
    }

    /**
     * Hierarchie construite depuis l'enum Role : chaque role a aussi les droits du role precedent.
     *
     * @return hierarchie des roles
     */
    @Bean
    static RoleHierarchy roleHierarchy() {
        RoleHierarchyImpl.Builder builder = RoleHierarchyImpl.withDefaultRolePrefix();
        for (Role role : Role.values()) {
            if (role.getRolePrecedent() != null) {
                builder.role(role.name()).implies(role.getRolePrecedent().name());
            }
        }
        return builder.build();
    }

    /**
     * Chaine de filtres : pas de session, pas de CSRF, jeton lu par JwtAuthenticationFilter.
     *
     * @param http               configuration HTTP de Spring Security
     * @param jwtService         lecture des jetons
     * @param userDetailsService chargement de l'utilisateur du jeton
     * @return chaine de filtres
     * @throws Exception erreur de configuration
     */
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService,
                                            UserDetailsService userDetailsService) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // lit "Authorization: Bearer <jeton>" avant les filtres d'authentification de Spring
                .addFilterBefore(new JwtAuthenticationFilter(jwtService, userDetailsService),
                        UsernamePasswordAuthenticationFilter.class)
                // non authentifie -> 401 (sans httpBasic, Spring renverrait 403)
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error").permitAll()
                        // login public ; refresh et logout aussi : ils se servent du cookie du refresh token (Refresh Token ETNC), pas du jeton
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/login/", "/api/auth/refresh", "/api/auth/refresh/",
                                "/api/auth/logout", "/api/auth/logout/").permitAll()
                        // inscription : par définition, on n'a pas encore de compte
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/register/").permitAll()
                        // boutique : tout le monde peut lire les configs (GET seulement), sans jeton
                        .requestMatchers(HttpMethod.GET, "/api/configs/**").permitAll()
                        // chatbot : utilisable sans compte (RG4)
                        .requestMatchers("/api/chat/**").permitAll()
                        // espace client : l'ADMIN passe aussi, grâce à la hiérarchie des rôles (RG2)
                        .requestMatchers("/api/liste-souhaits/**", "/api/panier/**", "/api/commandes/**").hasRole(Role.CLIENT.name())
                        // administration : en plus du RoleRequis des controllers, pour qu'une route oubliée reste fermée
                        .requestMatchers("/api/admin/**").hasRole(Role.ADMIN.name())
                        .anyRequest().authenticated()
                );
        return http.build();
    }

    /**
     * Utilise par /api/auth/login pour verifier login et mot de passe (UtilisateurDetailsService + BCrypt).
     *
     * @param configuration configuration d'authentification de Spring
     * @return gestionnaire d'authentification
     * @throws Exception erreur de configuration
     */
    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    /**
     * Hachage des mots de passe en BCrypt, prefixe {bcrypt} : l'algorithme pourra evoluer sans casser les anciens.
     *
     * @return encodeur des mots de passe
     */
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /**
     * Configure le gestionnaire d'expressions de sécurité pour prendre en compte
     * la hiérarchie des rôles de l'application.
     *
     * <p>Permet notamment à un utilisateur possédant le rôle ADMIN de bénéficier
     * des autorisations associées au rôle CLIENT, conformément à la hiérarchie
     * définie dans la configuration de sécurité.</p>
     *
     * @param roleHierarchy hiérarchie des rôles définie dans l'application
     * @return le gestionnaire d'expressions de sécurité configuré
     *         avec la hiérarchie des rôles
     */
    @Bean
    static MethodSecurityExpressionHandler methodSecurityExpressionHandler(
        RoleHierarchy roleHierarchy) {
        DefaultMethodSecurityExpressionHandler handler =
            new DefaultMethodSecurityExpressionHandler();
        handler.setRoleHierarchy(roleHierarchy);
        return handler;
    }
}
