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
 * e-mail = nom du rôle en minuscules + @smartshop.fr, mot de passe = nom du rôle (ex. admin@smartshop.fr / admin).
 * Le service hache le mot de passe. Comptes notés dans docs/demo.md.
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
            String nomRole = role.name().toLowerCase();
            // prénom affiché dans le menu : « Admin » ou « Client »
            String prenom = role.name().charAt(0) + nomRole.substring(1);
            serviceUtilisateur.create(new Utilisateur("SmartShop", prenom, nomRole + "@smartshop.fr", nomRole, role));
        }
    }
}
