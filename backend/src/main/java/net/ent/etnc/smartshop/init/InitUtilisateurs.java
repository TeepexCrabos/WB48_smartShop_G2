package net.ent.etnc.smartshop.init;

import net.ent.etnc.smartshop.models.entities.Utilisateur;
import net.ent.etnc.smartshop.models.entities.references.Role;
import net.ent.etnc.smartshop.models.services.ServiceUtilisateur;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Un utilisateur de test par role, cree au demarrage si la table est vide (avant InitData) :
 * login = mot de passe = nom du role en minuscules (ex. admin / admin). Le service hache le mot de passe.
 */
@Component
@Order(0)
@RequiredArgsConstructor
public class InitUtilisateurs implements CommandLineRunner {

    /** Acces aux utilisateurs. */
    private final ServiceUtilisateur serviceUtilisateur;

    @Override
    public void run(String... args) {
        if (serviceUtilisateur.count() > 0) {
            return;
        }
        for (Role role : Role.values()) {
            String login = role.name().toLowerCase();
            serviceUtilisateur.create(new Utilisateur(login, login, role));
        }
    }
}
