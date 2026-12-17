
package net.ent.etnc.smartshop.models.services.impl;

import net.ent.etnc.smartshop.models.entities.*;
import net.ent.etnc.smartshop.models.entities.references.FormatCarteMere;
import net.ent.etnc.smartshop.models.entities.references.TypeRefroidissement;
import net.ent.etnc.smartshop.models.services.ServiceCompatibilite;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class ServiceCompatibiliteImpl implements ServiceCompatibilite {

    /**
     * Vérifie une configuration complète.
     *
     * Toutes les pièces obligatoires doivent être présentes.
     * La carte graphique reste facultative.
     */
    @Override
    public List<String> verifier(Configuration configuration) {
        List<String> erreurs = new ArrayList<>();

        if (configuration == null) {
            erreurs.add("La configuration est obligatoire.");
            return erreurs;
        }

        verifierComposition(configuration, erreurs);

        verifierSocket(configuration, erreurs);
        verifierMemoire(configuration, erreurs);
        verifierFormat(configuration, erreurs);
        verifierCarteGraphique(configuration, erreurs);
        verifierAffichage(configuration, erreurs);
        verifierAlimentation(configuration, erreurs);
        verifierRefroidissement(configuration, erreurs);

        return erreurs;
    }

    /**
     * Vérifie une configuration en cours de construction.
     *
     * Les règles ne sont exécutées que lorsque les composants
     * nécessaires sont présents.
     */
    @Override
    public List<String> verifierPartielle(Configuration configuration) {
        List<String> erreurs = new ArrayList<>();

        if (configuration == null) {
            erreurs.add("La configuration est obligatoire.");
            return erreurs;
        }

        verifierSocket(configuration, erreurs);
        verifierMemoire(configuration, erreurs);
        verifierFormat(configuration, erreurs);
        verifierCarteGraphique(configuration, erreurs);
        verifierAlimentationPartielle(configuration, erreurs);
        verifierRefroidissement(configuration, erreurs);

        /*
         * R6 n'est pas vérifiée ici :
         * une carte graphique absente peut simplement ne pas avoir
         * encore été sélectionnée.
         *
         * RG11 n'est pas vérifiée non plus :
         * les composants manquants sont autorisés à cette étape.
         */

        return erreurs;
    }

    // ---------------------------------------------------------
    // RG11 - Composition
    // ---------------------------------------------------------

    private void verifierComposition(
        Configuration configuration,
        List<String> erreurs
    ) {
        if (configuration.getProcesseur() == null) {
            erreurs.add("La configuration doit contenir un processeur.");
        }

        if (configuration.getCarteMere() == null) {
            erreurs.add("La configuration doit contenir une carte mère.");
        }

        if (configuration.getMemoire() == null) {
            erreurs.add("La configuration doit contenir une mémoire RAM.");
        }

        if (configuration.getBoitier() == null) {
            erreurs.add("La configuration doit contenir un boîtier.");
        }

        if (configuration.getAlimentation() == null) {
            erreurs.add("La configuration doit contenir une alimentation.");
        }

        if (configuration.getRefroidissement() == null) {
            erreurs.add("La configuration doit contenir un refroidissement.");
        }

        if (configuration.getStockage() == null) {
            erreurs.add("La configuration doit contenir un stockage.");
        }
    }

    // ---------------------------------------------------------
    // R1 - Socket processeur / carte mère
    // ---------------------------------------------------------

    private void verifierSocket(
        Configuration configuration,
        List<String> erreurs
    ) {
        Processeur processeur = configuration.getProcesseur();
        CarteMere carteMere = configuration.getCarteMere();

        if (processeur == null || carteMere == null) {
            return;
        }

        if (processeur.getSocket() != null
            && carteMere.getSocket() != null
            && !processeur.getSocket().equals(carteMere.getSocket())) {

            erreurs.add(
                "R1 : le socket " + processeur.getSocket().getLibelle()
                    + " du processeur ne correspond pas au socket " + carteMere.getSocket().getLibelle()
                    + " de la carte mère."
            );
        }
    }

    // ---------------------------------------------------------
    // R2 et R3 - Mémoire RAM
    // ---------------------------------------------------------

    private void verifierMemoire(
        Configuration configuration,
        List<String> erreurs
    ) {
        Processeur processeur = configuration.getProcesseur();
        CarteMere carteMere = configuration.getCarteMere();
        Memoire memoire = configuration.getMemoire();

        if (memoire == null) {
            return;
        }

        // R2 - Type de mémoire compatible avec la carte mère
        if (carteMere != null
            && memoire.getTypeMemoire() != null
            && carteMere.getTypeMemoire() != null) {

            if (memoire.getTypeMemoire() != carteMere.getTypeMemoire()) {
                erreurs.add(
                    "R2 : Le type de mémoire RAM n'est pas compatible avec la carte mère."
                );
            }
        }

        // R2 - Type de mémoire supporté par le processeur
        if (processeur != null && memoire.getTypeMemoire() != null) {

            boolean supporte = switch (memoire.getTypeMemoire()) {
                case DDR4 -> processeur.isSupporteDdr4();
                case DDR5 -> processeur.isSupporteDdr5();
            };

            if (!supporte) {
                erreurs.add(
                    "R2 : Le processeur ne prend pas en charge le type de mémoire RAM sélectionné."
                );
            }
        }

        // R3 - Nombre de barrettes
        if (carteMere != null
            && memoire.getNbBarrettes() != null
            && carteMere.getNbSlotsRam() != null
            && memoire.getNbBarrettes() > carteMere.getNbSlotsRam()) {

            erreurs.add(
                "R3 : Le nombre de barrettes RAM dépasse le nombre d'emplacements disponibles sur la carte mère."
            );
        }

        // R3 - Capacité totale
        if (carteMere != null
            && memoire.getCapaciteTotaleGo() != null
            && carteMere.getRamMaxGo() != null
            && memoire.getCapaciteTotaleGo() > carteMere.getRamMaxGo()) {

            erreurs.add(
                "R3 : La capacité totale de mémoire RAM dépasse la capacité maximale supportée par la carte mère."
            );
        }
    }

    // ---------------------------------------------------------
    // R4 - Format carte mère / boîtier
    // ---------------------------------------------------------

    private void verifierFormat(
        Configuration configuration,
        List<String> erreurs
    ) {
        CarteMere carteMere = configuration.getCarteMere();
        Boitier boitier = configuration.getBoitier();

        if (carteMere == null || boitier == null) {
            return;
        }

        FormatCarteMere formatCarteMere = carteMere.getFormat();
        FormatCarteMere formatMax = boitier.getFormatMax();

        if (formatCarteMere != null
            && formatMax != null
            && formatCarteMere.ordinal() > formatMax.ordinal()) {

            erreurs.add(
                "R4 : Le format de la carte mère est trop grand pour le boîtier."
            );
        }
    }

    // ---------------------------------------------------------
    // R5 - Longueur carte graphique / boîtier
    // ---------------------------------------------------------

    private void verifierCarteGraphique(
        Configuration configuration,
        List<String> erreurs
    ) {
        CarteGraphique carteGraphique = configuration.getCarteGraphique();
        Boitier boitier = configuration.getBoitier();

        if (carteGraphique == null || boitier == null) {
            return;
        }

        if (carteGraphique.getLongueurMm() != null
            && boitier.getLongueurGpuMaxMm() != null
            && carteGraphique.getLongueurMm()
            > boitier.getLongueurGpuMaxMm()) {

            erreurs.add(
                "R5 : La carte graphique est trop longue pour le boîtier."
            );
        }
    }

    // ---------------------------------------------------------
    // R6 - Affichage sans carte graphique dédiée
    // ---------------------------------------------------------

    private void verifierAffichage(
        Configuration configuration,
        List<String> erreurs
    ) {
        Processeur processeur = configuration.getProcesseur();

        if (processeur == null) {
            return;
        }

        if (configuration.getCarteGraphique() == null
            && !processeur.isGraphiqueIntegre()) {

            erreurs.add(
                "R6 : Aucune carte graphique dédiée n'est présente et le processeur ne possède pas de circuit graphique intégré."
            );
        }
    }

    // ---------------------------------------------------------
    // R7 - Puissance alimentation
    // ---------------------------------------------------------

    private void verifierAlimentation(
        Configuration configuration,
        List<String> erreurs
    ) {
        Processeur processeur = configuration.getProcesseur();
        CarteGraphique gpu = configuration.getCarteGraphique();
        Alimentation alimentation = configuration.getAlimentation();

        if (processeur == null || alimentation == null) {
            return;
        }

        if (processeur.getTdpW() == null
            || alimentation.getPuissanceW() == null) {
            return;
        }

        int tdpGpu = 0;

        if (gpu != null) {
            if (gpu.getTdpW() == null) {
                return;
            }

            tdpGpu = gpu.getTdpW();
        }

        // Calcul : (TDP CPU + TDP GPU + 75 W) * 1,3
        BigDecimal puissanceMinimum = BigDecimal.valueOf(processeur.getTdpW())
            .add(BigDecimal.valueOf(tdpGpu))
            .add(BigDecimal.valueOf(75))
            .multiply(new BigDecimal("1.3"));

        BigDecimal puissanceDisponible =
            BigDecimal.valueOf(alimentation.getPuissanceW());

        if (puissanceDisponible.compareTo(puissanceMinimum) < 0) {
            erreurs.add(
                "R7 : La puissance de l'alimentation est insuffisante par rapport à la consommation estimée des composants."
            );
        }

        // Puissance recommandée par le fabricant de la carte graphique
        if (gpu != null
            && gpu.getAlimRecommandeeW() != null
            && alimentation.getPuissanceW() < gpu.getAlimRecommandeeW()) {

            erreurs.add(
                "R7 : La puissance de l'alimentation est inférieure à celle recommandée pour la carte graphique."
            );
        }
    }

    /**
     * En configuration partielle, on ne peut pas considérer
     * l'absence de GPU comme un choix définitif.
     *
     * Le calcul de puissance est donc effectué uniquement
     * lorsqu'un GPU est déjà sélectionné.
     */
    private void verifierAlimentationPartielle(
        Configuration configuration,
        List<String> erreurs
    ) {
        if (configuration.getCarteGraphique() == null) {
            return;
        }

        verifierAlimentation(configuration, erreurs);
    }

    // ---------------------------------------------------------
    // R8 - Refroidissement
    // ---------------------------------------------------------

    private void verifierRefroidissement(
        Configuration configuration,
        List<String> erreurs
    ) {
        Processeur processeur = configuration.getProcesseur();
        Refroidissement refroidissement = configuration.getRefroidissement();
        Boitier boitier = configuration.getBoitier();

        if (processeur == null || refroidissement == null) {
            return;
        }

        // Compatibilité du socket
        if (processeur.getSocket() != null
            && !refroidissement.getSockets().contains(processeur.getSocket())) {

            erreurs.add(
                "R8 : Le système de refroidissement n'est pas compatible avec le socket du processeur."
            );
        }

        if (boitier == null) {
            return;
        }

        TypeRefroidissement type = refroidissement.getTypeRefroidissement();

        if (type == null) {
            return;
        }

        // Refroidissement à air
        if (type == TypeRefroidissement.AIR) {

            if (refroidissement.getHauteurMm() != null
                && boitier.getHauteurVentiradMaxMm() != null
                && refroidissement.getHauteurMm()
                > boitier.getHauteurVentiradMaxMm()) {

                erreurs.add(
                    "R8 : La hauteur du ventirad dépasse la hauteur maximale acceptée par le boîtier."
                );
            }
        }

        // Watercooling
        if (type == TypeRefroidissement.WATERCOOLING) {

            if (refroidissement.getTailleRadiateurMm() != null
                && boitier.getRadiateurMaxMm() != null
                && refroidissement.getTailleRadiateurMm()
                > boitier.getRadiateurMaxMm()) {

                erreurs.add(
                    "R8 : La taille du radiateur dépasse celle acceptée par le boîtier."
                );
            }
        }
    }
}
