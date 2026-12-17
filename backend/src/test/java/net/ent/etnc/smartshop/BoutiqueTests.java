package net.ent.etnc.smartshop;

import jakarta.persistence.EntityManager;
import jakarta.servlet.Filter;
import net.ent.etnc.smartshop.models.entities.*;
import net.ent.etnc.smartshop.models.entities.references.*;
import net.ent.etnc.smartshop.models.services.ServiceConfiguration;
import net.ent.etnc.smartshop.models.services.ServicePiece;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * API de la boutique, appelée sans jeton sur la vraie base PostgreSQL.
 * Transactional : chaque test crée ses données, puis tout est annulé.
 * <p>
 * Les pièces communes valent 800 € avec le montage (50 €) ; la carte graphique fait la différence.
 */
@SpringBootTest
@Transactional
class BoutiqueTests {

    @Autowired
    private WebApplicationContext contexte;

    @Autowired
    private EntityManager em;

    @Autowired
    private ServicePiece servicePiece;

    @Autowired
    private ServiceConfiguration serviceConfiguration;

    private MockMvc mvc;

    private Marque marque;
    private Processeur processeur;
    private CarteMere carteMere;
    private Memoire memoire;
    private Alimentation alimentation;
    private Boitier boitier;
    private Refroidissement refroidissement;
    private Stockage stockage;

    /** JEU, 800 + 600 = 1400 €, note 4.5, 1 vente. */
    private Configuration jeu;
    /** JEU, 800 + 900 = 1700 €, promo de 15 % en cours : 1445 €, note 4.0, 2 ventes. */
    private Configuration jeuPromo;
    /** JEU, 800 + 1200 = 2000 €, promotion terminée hier, sans note, seulement dans un panier. */
    private Configuration jeuCher;
    /** BUREAUTIQUE, sans carte graphique : 800 €, note 3.5. */
    private Configuration bureau;

    @BeforeEach
    void creerDonnees() {
        // le vrai filtre de sécurité est branché : un 401 ferait échouer les tests
        mvc = MockMvcBuilders.webAppContextSetup(contexte)
                .addFilters(contexte.getBean("springSecurityFilterChain", Filter.class)).build();
        // cache le catalogue chargé au démarrage, s'il y en a un (annulé à la fin du test)
        em.createQuery("update Configuration c set c.supprime = true").executeUpdate();

        marque = new Marque("Marque de test");
        em.persist(marque);
        Socket socket = new Socket("Socket de test");
        em.persist(socket);

        processeur = piece(new Processeur(), "CPU", "200");
        processeur.setSocket(socket);
        processeur.setSupporteDdr5(true);
        processeur.setTdpW(65);
        processeur.setGraphiqueIntegre(true);
        processeur.setNbCoeurs(8);
        processeur.setFrequenceGhz(new BigDecimal("3.80"));
        carteMere = piece(new CarteMere(), "Carte mère", "150");
        carteMere.setSocket(socket);
        carteMere.setTypeMemoire(TypeMemoire.DDR5);
        carteMere.setFormat(FormatCarteMere.MATX);
        carteMere.setNbSlotsRam(4);
        carteMere.setRamMaxGo(128);
        carteMere.setChipset("B650");
        memoire = piece(new Memoire(), "RAM", "100");
        memoire.setTypeMemoire(TypeMemoire.DDR5);
        memoire.setNbBarrettes(2);
        memoire.setCapaciteTotaleGo(32);
        memoire.setFrequenceMhz(6000);
        alimentation = piece(new Alimentation(), "Alim", "90");
        alimentation.setPuissanceW(750);
        alimentation.setCertification("80+ Gold");
        boitier = piece(new Boitier(), "Boîtier", "80");
        boitier.setFormatMax(FormatCarteMere.ATX);
        boitier.setLongueurGpuMaxMm(360);
        boitier.setHauteurVentiradMaxMm(165);
        boitier.setRadiateurMaxMm(0);
        refroidissement = piece(new Refroidissement(), "Ventirad", "40");
        refroidissement.setTypeRefroidissement(TypeRefroidissement.AIR);
        refroidissement.setHauteurMm(155);
        refroidissement.ajouterSocket(socket);
        stockage = piece(new Stockage(), "SSD", "90");
        stockage.setTypeStockage(TypeStockage.NVME);
        stockage.setCapaciteGo(1000);
        for (Piece p : new Piece[]{processeur, carteMere, memoire, alimentation, boitier, refroidissement, stockage}) {
            em.persist(p);
        }

        LocalDate aujourdhui = LocalDate.now();
        jeu = configuration("Jeu", UsagePrincipal.JEU, "600", "4.5");
        jeuPromo = configuration("Jeu promo", UsagePrincipal.JEU, "900", "4.0");
        // bornes comprises : la promotion dure seulement aujourd'hui
        promo(jeuPromo, 15, aujourdhui, aujourdhui);
        jeuCher = configuration("Jeu cher", UsagePrincipal.JEU, "1200", null);
        promo(jeuCher, 50, aujourdhui.minusDays(10), aujourdhui.minusDays(1));
        bureau = configuration("Bureau", UsagePrincipal.BUREAUTIQUE, null, "3.5");

        Utilisateur client = new Utilisateur("Test", "Client", "client-test@smartshop.fr", "x", Role.CLIENT);
        em.persist(client);
        commande(client, StatutCommande.VALIDEE, jeu, jeuPromo);
        commande(client, StatutCommande.VALIDEE, jeuPromo);
        commande(client, StatutCommande.PANIER, jeuCher);
        vider();
    }

    @Test
    void boutiqueSixParPage() throws Exception {
        for (int i = 0; i < 4; i++) {
            configuration("Autre " + i, UsagePrincipal.CREATION, null, null);
        }
        vider();
        appeler("").andExpect(jsonPath("$.content", hasSize(6)))
                .andExpect(jsonPath("$.page.size").value(6))
                .andExpect(jsonPath("$.page.totalElements").value(8))
                .andExpect(jsonPath("$.page.totalPages").value(2));
        appeler("?page=1").andExpect(jsonPath("$.content", hasSize(2)));
        appeler("?page=9").andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void filtreUsageEtBudgetSurLePrixRemise() throws Exception {
        // jeuPromo coûte 1700 € mais 1445 € en promotion : il passe ; jeuCher (2000 €) non
        noms("?usage=JEU&budgetMax=1500", "$.content[*].nom", "Jeu", "Jeu promo");
        noms("?budgetMax=800", "$.content[*].nom", "Bureau");
        // champs laissés vides dans le formulaire du front
        appeler("?usage=&budgetMax=").andExpect(jsonPath("$.content", hasSize(4)));
    }

    @Test
    void miniature() throws Exception {
        appeler("?usage=JEU")
                .andExpect(jsonPath("$.content[0].prixTotal").value(1400.0))
                .andExpect(jsonPath("$.content[0].prixRemise").value(nullValue()))
                .andExpect(jsonPath("$.content[0].nomCarteGraphique").value("GPU Jeu"))
                .andExpect(jsonPath("$.content[0].incomplete").value(false))
                .andExpect(jsonPath("$.content[1].prixTotal").value(1700.0))
                .andExpect(jsonPath("$.content[1].prixRemise").value(1445.0))
                .andExpect(jsonPath("$.content[1].promoPourcentage").value(15))
                // promotion terminée hier
                .andExpect(jsonPath("$.content[2].prixRemise").value(nullValue()))
                .andExpect(jsonPath("$.content[2].promoPourcentage").value(nullValue()));
        appeler("?usage=BUREAUTIQUE")
                .andExpect(jsonPath("$.content[0].nomCarteGraphique").value("Graphique intégré"));
    }

    @Test
    void ficheComplete() throws Exception {
        appeler("/" + jeuPromo.getId())
                .andExpect(jsonPath("$.nom").value("Jeu promo"))
                .andExpect(jsonPath("$.prixRemise").value(1445.0))
                .andExpect(jsonPath("$.fraisMontage").value(50.0))
                .andExpect(jsonPath("$.nbVentes").value(2))
                .andExpect(jsonPath("$.pieces", hasSize(8)))
                .andExpect(jsonPath("$.pieces[0].type").value("PROCESSEUR"))
                .andExpect(jsonPath("$.pieces[0].marque").value("Marque de test"))
                .andExpect(jsonPath("$.pieces[0].caracteristiques.Socket").value("Socket de test"))
                .andExpect(jsonPath("$.pieces[6].caracteristiques.Sockets").value("Socket de test"));
        // un panier n'est pas une vente
        appeler("/" + jeuCher.getId()).andExpect(jsonPath("$.nbVentes").value(0));
        appeler("/" + bureau.getId()).andExpect(jsonPath("$.pieces", hasSize(7)));
    }

    @Test
    void ficheIntrouvable() throws Exception {
        mvc.perform(get("/api/configs/999999999")).andExpect(status().isNotFound());
        serviceConfiguration.deleteById(jeu.getId());
        vider();
        mvc.perform(get("/api/configs/" + jeu.getId())).andExpect(status().isNotFound());
        appeler("").andExpect(jsonPath("$.content", hasSize(3)));
        serviceConfiguration.restoreSoftDelete(jeu.getId());
        vider();
        appeler("/" + jeu.getId());
    }

    @Test
    void blocsAccueil() throws Exception {
        noms("/promotions", "$[*].nom", "Jeu promo");
        noms("/meilleures-ventes?limite=2", "$[*].nom", "Jeu promo", "Jeu");
        // jeuCher n'a pas de note : il est dernier
        noms("/mieux-notees", "$[*].nom", "Jeu", "Jeu promo", "Bureau", "Jeu cher");
    }

    @Test
    void pieceSupprimeeRendLaConfigurationIncomplete() throws Exception {
        servicePiece.deleteById(jeuPromo.getCarteGraphique().getId());
        vider();
        // toujours visible, avec son prix et toutes ses pièces
        appeler("/" + jeuPromo.getId())
                .andExpect(jsonPath("$.incomplete").value(true))
                .andExpect(jsonPath("$.prixTotal").value(1700.0))
                .andExpect(jsonPath("$.pieces", hasSize(8)));
        appeler("").andExpect(jsonPath("$.content", hasSize(4)));
        // mais plus mise en avant sur l'accueil
        noms("/promotions", "$[*].nom");
        noms("/meilleures-ventes?limite=1", "$[*].nom", "Jeu");
        noms("/mieux-notees", "$[*].nom", "Jeu", "Bureau", "Jeu cher");

        servicePiece.restoreSoftDelete(jeuPromo.getCarteGraphique().getId());
        vider();
        appeler("/" + jeuPromo.getId()).andExpect(jsonPath("$.incomplete").value(false));
    }

    @Test
    void prixSuitLePrixDesPieces() throws Exception {
        em.find(Piece.class, stockage.getId()).setPrix(new BigDecimal("100.01"));
        vider();
        appeler("/" + jeu.getId()).andExpect(jsonPath("$.prixTotal").value(1410.01));
        // 1710.01 x 0.85 = 1453.5085, arrondi à 2 décimales
        appeler("/" + jeuPromo.getId()).andExpect(jsonPath("$.prixRemise").value(1453.51));
    }

    @Test
    void parametresInvalides() throws Exception {
        for (String url : new String[]{"?usage=INCONNU", "?budgetMax=abc", "/abc", "/promotions?limite=0"}) {
            mvc.perform(get("/api/configs" + url)).andExpect(status().isBadRequest());
        }
    }

    /** Envoie tout en base et oublie les objets : la suite relit vraiment la base. */
    private void vider() {
        em.flush();
        em.clear();
    }

    private ResultActions appeler(String url) throws Exception {
        return mvc.perform(get("/api/configs" + url)).andExpect(status().isOk());
    }

    private void noms(String url, String chemin, String... attendus) throws Exception {
        appeler(url).andExpect(jsonPath(chemin, is(List.of(attendus))));
    }

    private <T extends Piece> T piece(T piece, String nom, String prix) {
        piece.setNom(nom);
        piece.setPrix(new BigDecimal(prix));
        piece.setMarque(marque);
        return piece;
    }

    private Configuration configuration(String nom, UsagePrincipal usage, String prixGpu, String note) {
        Configuration c = new Configuration();
        c.setNom(nom);
        c.setUsagePrincipal(usage);
        c.setFraisMontage(new BigDecimal("50"));
        c.setNote(note == null ? null : new BigDecimal(note));
        c.setProcesseur(processeur);
        c.setCarteMere(carteMere);
        c.setMemoire(memoire);
        c.setAlimentation(alimentation);
        c.setBoitier(boitier);
        c.setRefroidissement(refroidissement);
        c.setStockage(stockage);
        if (prixGpu != null) {
            CarteGraphique gpu = piece(new CarteGraphique(), "GPU " + nom, prixGpu);
            gpu.setLongueurMm(300);
            gpu.setTdpW(220);
            gpu.setAlimRecommandeeW(650);
            gpu.setVramGo(12);
            em.persist(gpu);
            c.setCarteGraphique(gpu);
        }
        em.persist(c);
        return c;
    }

    private void promo(Configuration c, int pourcentage, LocalDate debut, LocalDate fin) {
        c.setPromoPourcentage(pourcentage);
        c.setPromoDebut(debut);
        c.setPromoFin(fin);
    }

    private void commande(Utilisateur client, StatutCommande statut, Configuration... configurations) {
        Commande commande = new Commande(client);
        commande.setStatut(statut);
        if (statut == StatutCommande.VALIDEE) {
            commande.setDateValidation(LocalDate.now());
        }
        for (Configuration c : configurations) {
            commande.ajouterConfiguration(c);
        }
        em.persist(commande);
    }
}
