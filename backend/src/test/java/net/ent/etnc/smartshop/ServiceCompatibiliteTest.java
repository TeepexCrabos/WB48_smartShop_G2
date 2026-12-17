package net.ent.etnc.smartshop;

import net.ent.etnc.smartshop.models.services.impl.ServiceCompatibiliteImpl;
import net.ent.etnc.smartshop.models.entities.*;
import net.ent.etnc.smartshop.models.entities.references.FormatCarteMere;
import net.ent.etnc.smartshop.models.entities.references.TypeMemoire;
import net.ent.etnc.smartshop.models.entities.references.TypeRefroidissement;
import net.ent.etnc.smartshop.models.services.ServiceCompatibilite;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ServiceCompatibiliteTest {

    private ServiceCompatibilite service;
    private Configuration configuration;

    @BeforeEach
    void setUp() {
        service = new ServiceCompatibiliteImpl();
        configuration = creerConfigurationValide();
    }

    // ---------------------------------------------------------
    // Configuration de référence
    // ---------------------------------------------------------

    private Configuration creerConfigurationValide() {

        Socket socket = new Socket();
        socket.setLibelle("AM5");

        Processeur cpu = new Processeur();
        cpu.setSocket(socket);
        cpu.setSupporteDdr4(false);
        cpu.setSupporteDdr5(true);
        cpu.setGraphiqueIntegre(true);
        cpu.setTdpW(100);

        CarteMere carteMere = new CarteMere();
        carteMere.setSocket(socket);
        carteMere.setTypeMemoire(TypeMemoire.DDR5);
        carteMere.setFormat(FormatCarteMere.MATX);
        carteMere.setNbSlotsRam(4);
        carteMere.setRamMaxGo(128);

        Memoire memoire = new Memoire();
        memoire.setTypeMemoire(TypeMemoire.DDR5);
        memoire.setNbBarrettes(2);
        memoire.setCapaciteTotaleGo(32);
        memoire.setFrequenceMhz(6000);

        CarteGraphique gpu = new CarteGraphique();
        gpu.setLongueurMm(280);
        gpu.setTdpW(200);
        gpu.setAlimRecommandeeW(500);
        gpu.setVramGo(12);

        Alimentation alimentation = new Alimentation();
        alimentation.setPuissanceW(650);
        alimentation.setCertification("80+ Gold");

        Boitier boitier = new Boitier();
        boitier.setFormatMax(FormatCarteMere.ATX);
        boitier.setLongueurGpuMaxMm(350);
        boitier.setHauteurVentiradMaxMm(170);
        boitier.setRadiateurMaxMm(360);

        Refroidissement refroidissement = new Refroidissement();
        refroidissement.setTypeRefroidissement(TypeRefroidissement.AIR);
        refroidissement.setHauteurMm(155);
        refroidissement.ajouterSocket(socket);

        Stockage stockage = new Stockage();

        Configuration config = new Configuration();
        config.setProcesseur(cpu);
        config.setCarteMere(carteMere);
        config.setMemoire(memoire);
        config.setCarteGraphique(gpu);
        config.setAlimentation(alimentation);
        config.setBoitier(boitier);
        config.setRefroidissement(refroidissement);
        config.setStockage(stockage);

        return config;
    }

    private boolean contientErreur(String fragment) {
        return service.verifier(configuration)
            .stream()
            .anyMatch(erreur -> erreur.contains(fragment));
    }

    // ---------------------------------------------------------
    // Test de référence
    // ---------------------------------------------------------

    @Test
    void configurationValideNeDoitAvoirAucuneErreur() {

        List<String> erreurs = service.verifier(configuration);

        assertTrue(erreurs.isEmpty(), () -> erreurs.toString());
    }

    // ---------------------------------------------------------
    // R1 - Socket
    // ---------------------------------------------------------

    @Test
    void socketIncompatibleDoitProduireUneErreur() {

        Socket autreSocket = new Socket();
        autreSocket.setLibelle("AM4");

        configuration.getCarteMere().setSocket(autreSocket);

        assertTrue(contientErreur("socket"));
    }

    // ---------------------------------------------------------
    // R2 - Type de mémoire
    // ---------------------------------------------------------

    @Test
    void typeMemoireIncompatibleAvecCarteMereDoitProduireUneErreur() {

        configuration.getMemoire().setTypeMemoire(TypeMemoire.DDR4);

        assertTrue(contientErreur("type de mémoire"));
    }

    @Test
    void processeurNeSupportantPasLaMemoireDoitProduireUneErreur() {

        configuration.getProcesseur().setSupporteDdr5(false);
        configuration.getProcesseur().setSupporteDdr4(true);

        assertTrue(contientErreur("processeur ne prend pas en charge"));
    }

    // ---------------------------------------------------------
    // R3 - Quantité de mémoire
    // ---------------------------------------------------------

    @Test
    void tropDeBarrettesDoitProduireUneErreur() {

        configuration.getMemoire().setNbBarrettes(5);

        assertTrue(contientErreur("nombre de barrettes"));
    }

    @Test
    void capaciteRamTropImportanteDoitProduireUneErreur() {

        configuration.getMemoire().setCapaciteTotaleGo(256);

        assertTrue(contientErreur("capacité totale"));
    }

    // ---------------------------------------------------------
    // R4 - Format carte mère / boîtier
    // ---------------------------------------------------------

    @Test
    void formatCarteMereTropGrandDoitProduireUneErreur() {

        configuration.getCarteMere().setFormat(FormatCarteMere.ATX);
        configuration.getBoitier().setFormatMax(FormatCarteMere.MATX);

        assertTrue(contientErreur("format de la carte mère"));
    }

    // ---------------------------------------------------------
    // R5 - Longueur carte graphique
    // ---------------------------------------------------------

    @Test
    void carteGraphiqueTropLongueDoitProduireUneErreur() {

        configuration.getCarteGraphique().setLongueurMm(400);

        assertTrue(contientErreur("carte graphique est trop longue"));
    }

    // ---------------------------------------------------------
    // R6 - Circuit graphique intégré
    // ---------------------------------------------------------

    @Test
    void absenceGpuEtAbsenceGraphiqueIntegreDoitProduireUneErreur() {

        configuration.setCarteGraphique(null);
        configuration.getProcesseur().setGraphiqueIntegre(false);

        assertTrue(contientErreur("circuit graphique intégré"));
    }

    @Test
    void absenceGpuAvecGraphiqueIntegreNeDoitPasProduireDErreurR6() {

        configuration.setCarteGraphique(null);
        configuration.getProcesseur().setGraphiqueIntegre(true);

        assertFalse(contientErreur("circuit graphique intégré"));
    }

    // ---------------------------------------------------------
    // R7 - Puissance alimentation
    // ---------------------------------------------------------

    @Test
    void alimentationInsuffisanteSelonCalculDoitProduireUneErreur() {

        /*
         * (100 + 200 + 75) * 1.3 = 487.5 W
         * 487 W est donc insuffisant.
         */
        configuration.getAlimentation().setPuissanceW(487);
        configuration.getCarteGraphique().setAlimRecommandeeW(400);

        assertTrue(contientErreur("consommation estimée"));
    }

    @Test
    void alimentationInferieureAuxRecommandationsGpuDoitProduireUneErreur() {

        configuration.getAlimentation().setPuissanceW(650);
        configuration.getCarteGraphique().setAlimRecommandeeW(700);

        assertTrue(contientErreur("recommandée pour la carte graphique"));
    }

    // ---------------------------------------------------------
    // R8 - Refroidissement
    // ---------------------------------------------------------

    @Test
    void socketRefroidissementIncompatibleDoitProduireUneErreur() {

        Refroidissement refroidissement =
            configuration.getRefroidissement();

        Socket autreSocket = new Socket();
        autreSocket.setLibelle("AM4");

        Refroidissement nouveauRefroidissement = new Refroidissement();
        nouveauRefroidissement.setTypeRefroidissement(TypeRefroidissement.AIR);
        nouveauRefroidissement.setHauteurMm(155);
        nouveauRefroidissement.ajouterSocket(autreSocket);

        configuration.setRefroidissement(nouveauRefroidissement);

        assertTrue(contientErreur("refroidissement n'est pas compatible"));
    }

    @Test
    void ventiradTropHautDoitProduireUneErreur() {

        configuration.getRefroidissement().setHauteurMm(180);

        assertTrue(contientErreur("hauteur du ventirad"));
    }

    @Test
    void radiateurWatercoolingTropGrandDoitProduireUneErreur() {

        configuration.getRefroidissement()
            .setTypeRefroidissement(TypeRefroidissement.WATERCOOLING);

        configuration.getRefroidissement().setTailleRadiateurMm(420);

        configuration.getBoitier().setRadiateurMaxMm(360);

        assertTrue(contientErreur("taille du radiateur"));
    }

    // ---------------------------------------------------------
    // RG11 - Composition
    // ---------------------------------------------------------

    @Test
    void stockageAbsentDoitProduireUneErreurDeComposition() {

        configuration.setStockage(null);

        assertTrue(contientErreur("stockage"));
    }

    // ---------------------------------------------------------
    // Configuration partielle
    // ---------------------------------------------------------

    @Test
    void configurationPartielleSansGpuNeDoitPasDeclencherR6() {

        Configuration partielle = new Configuration();

        Processeur cpu = new Processeur();
        cpu.setGraphiqueIntegre(false);
        cpu.setTdpW(100);

        partielle.setProcesseur(cpu);

        List<String> erreurs = service.verifierPartielle(partielle);

        assertFalse(erreurs.stream()
            .anyMatch(erreur -> erreur.contains("circuit graphique intégré")));
    }

    @Test
    void configurationPartielleDoitVerifierLesComposantsDejaPresents() {

        Configuration partielle = new Configuration();

        Socket socketCpu = new Socket();
        socketCpu.setLibelle("AM5");

        Socket socketCarteMere = new Socket();
        socketCarteMere.setLibelle("AM4");

        Processeur cpu = new Processeur();
        cpu.setSocket(socketCpu);

        CarteMere carteMere = new CarteMere();
        carteMere.setSocket(socketCarteMere);

        partielle.setProcesseur(cpu);
        partielle.setCarteMere(carteMere);

        List<String> erreurs = service.verifierPartielle(partielle);

        assertTrue(erreurs.stream()
            .anyMatch(erreur -> erreur.contains("socket")));
    }

    @Test
    void configurationPartielleNeDoitPasVerifierLaCompositionComplete() {

        Configuration partielle = new Configuration();

        partielle.setProcesseur(new Processeur());

        List<String> erreurs = service.verifierPartielle(partielle);

        assertFalse(erreurs.stream()
            .anyMatch(erreur -> erreur.contains("doit contenir")));
    }
}
