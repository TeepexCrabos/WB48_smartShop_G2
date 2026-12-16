package net.ent.etnc.smartshop.init;

import net.ent.etnc.smartshop.models.services.exception.ServiceException;
import lombok.RequiredArgsConstructor;
import net.datafaker.Faker;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Jeu de donnees aleatoires (Datafaker), cree au demarrage si les tables sont vides.
 */
@Component
@RequiredArgsConstructor
public class InitData implements CommandLineRunner {

    /** Generateur de donnees en francais. */
    private final Faker faker = new Faker(Locale.FRANCE);

    // TODO un champ par service utilise : private final ServiceXxx serviceXxx;
    // TODO une methode initXxx(nb) par entite : fake + Tab ici ; relier a une autre entite : fakel + Tab dans la methode

    @Override
    public void run(String... args) throws Exception {
        // TODO un appel par entite, entites sans cle etrangere d'abord, ex. initPcs(100);
    }
}
