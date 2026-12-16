package net.ent.etnc.smartshop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entrée du back Smart Shop.
 * <p>
 * C'est sur ce paquet (net.ent.etnc.smartshop) qu'on fait clic droit > New > Socle REST ETNC :
 * le kit crée alors tout le socle sous net.ent.etnc.smartshop.models.
 */
@SpringBootApplication
public class SmartshopApplication {

    /**
     * Démarre l'application Spring Boot (serveur web sur le port 8080).
     *
     * @param args les arguments de la ligne de commande
     */
    public static void main(String[] args) {
        SpringApplication.run(SmartshopApplication.class, args);
    }
}
