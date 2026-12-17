package net.ent.etnc.smartshop.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Lit l'en-tete "Authorization: Bearer <jeton>" de chaque requete.
 * Jeton valide : l'utilisateur est recharge depuis la base (role a jour, compte supprime refuse)
 * puis declare authentifie. Sinon la requete reste anonyme et recevra un 401.
 * Pas de Component : Spring Boot l'enregistrerait aussi comme filtre servlet global ; il est cree dans SecurityConfig.
 */
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    /** Debut de l'en-tete Authorization. */
    private static final String PREFIXE = "Bearer ";

    /** Lecture des jetons. */
    private final JwtService jwtService;

    /** Chargement de l'utilisateur du jeton. */
    private final UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(PREFIXE)
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                String login = jwtService.extraireLogin(header.substring(PREFIXE.length()));
                UserDetails utilisateur = userDetailsService.loadUserByUsername(login);
                // RG3 : le jeton d'un compte désactivé entre-temps ne marche plus (pas besoin d'attendre son expiration)
                if (!utilisateur.isEnabled()) {
                    throw new UsernameNotFoundException("Compte desactive");
                }
                var authentication = new UsernamePasswordAuthenticationToken(
                        utilisateur, null, utilisateur.getAuthorities());
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (JwtException | IllegalArgumentException | UsernameNotFoundException e) {
                // jeton invalide ou expire, ou utilisateur supprime : la requete reste non authentifiee
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }
}
