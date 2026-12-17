package net.ent.etnc.smartshop.security;

import net.ent.etnc.smartshop.models.entities.Utilisateur;
import net.ent.etnc.smartshop.models.services.ServiceUtilisateur;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Charge l'utilisateur qui se connecte depuis la table utilisateur.
 * Spring Security verifie ensuite le mot de passe et applique la hierarchie des roles.
 */
@Service
@RequiredArgsConstructor
public class UtilisateurDetailsService implements UserDetailsService {

    /** Acces aux utilisateurs. */
    private final ServiceUtilisateur serviceUtilisateur;

    @Override
    public UserDetails loadUserByUsername(String login) throws UsernameNotFoundException {
        Utilisateur utilisateur = serviceUtilisateur.findByLogin(login)
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur inconnu : " + login));
        return User.withUsername(utilisateur.getLogin())
                .password(utilisateur.getMotDePasse())
                .roles(utilisateur.getRole().name())
                // RG3 : compte désactivé -> Spring Security lève DisabledException au login
                .disabled(!utilisateur.isActif())
                .build();
    }
}
