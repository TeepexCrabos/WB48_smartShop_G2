package net.ent.etnc.smartshop;

import jakarta.persistence.EntityManager;
import jakarta.servlet.Filter;
import net.ent.etnc.smartshop.models.entities.*;
import net.ent.etnc.smartshop.models.entities.references.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * API d'administration (/api/admin), appelée avec le vrai filtre de sécurité sur la vraie base PostgreSQL.
 * Les comptes admin@smartshop.fr et client@smartshop.fr sont créés au démarrage par InitUtilisateurs.
 * Transactional : chaque test crée ses données, puis tout est annulé.
 */
@SpringBootTest
@Transactional
class AdminTests {

    @Autowired
    private WebApplicationContext contexte;

    @Autowired
    private EntityManager em;

    private MockMvc mvc;

    private Marque marque;
    private Processeur processeur;
    /** Configuration complète qui utilise le processeur. */
    private Configuration complete;
    /** Configuration qui utilise aussi le processeur, mais déjà incomplète (son SSD est supprimé). */
    private Configuration dejaIncomplete;
    /** Barrettes DDR4 : incompatibles avec la carte mère DDR5 et le processeur (règle R2). */
    private Memoire memoireDdr4;

    @BeforeEach
    void creerDonnees() {
        // le vrai filtre de sécurité est branché : c'est lui qui répond 401 ou 403
        mvc = MockMvcBuilders.webAppContextSetup(contexte)
                .addFilters(contexte.getBean("springSecurityFilterChain", Filter.class)).build();

        marque = new Marque("Marque admin test");
        em.persist(marque);
        Socket socket = new Socket("Socket admin test");
        em.persist(socket);

        processeur = piece(new Processeur(), "CPU admin test");
        processeur.setSocket(socket);
        processeur.setSupporteDdr5(true);
        processeur.setTdpW(65);
        processeur.setGraphiqueIntegre(true);
        processeur.setNbCoeurs(8);
        processeur.setFrequenceGhz(new BigDecimal("3.80"));
        CarteMere carteMere = piece(new CarteMere(), "Carte mère admin test");
        carteMere.setSocket(socket);
        carteMere.setTypeMemoire(TypeMemoire.DDR5);
        carteMere.setFormat(FormatCarteMere.MATX);
        carteMere.setNbSlotsRam(4);
        carteMere.setRamMaxGo(128);
        carteMere.setChipset("B650");
        Memoire memoire = piece(new Memoire(), "RAM admin test");
        memoire.setTypeMemoire(TypeMemoire.DDR5);
        memoire.setNbBarrettes(2);
        memoire.setCapaciteTotaleGo(32);
        memoire.setFrequenceMhz(6000);
        Alimentation alimentation = piece(new Alimentation(), "Alim admin test");
        alimentation.setPuissanceW(750);
        alimentation.setCertification("80+ Gold");
        Boitier boitier = piece(new Boitier(), "Boîtier admin test");
        boitier.setFormatMax(FormatCarteMere.ATX);
        boitier.setLongueurGpuMaxMm(360);
        boitier.setHauteurVentiradMaxMm(165);
        boitier.setRadiateurMaxMm(0);
        Refroidissement refroidissement = piece(new Refroidissement(), "Ventirad admin test");
        refroidissement.setTypeRefroidissement(TypeRefroidissement.AIR);
        refroidissement.setHauteurMm(155);
        refroidissement.ajouterSocket(socket);
        Stockage ssd = stockage("SSD admin test");
        Stockage ssdSupprime = stockage("SSD supprimé admin test");
        ssdSupprime.setSupprime(true);
        memoireDdr4 = piece(new Memoire(), "RAM DDR4 admin test");
        memoireDdr4.setTypeMemoire(TypeMemoire.DDR4);
        memoireDdr4.setNbBarrettes(2);
        memoireDdr4.setCapaciteTotaleGo(16);
        memoireDdr4.setFrequenceMhz(3200);
        for (Piece p : new Piece[]{processeur, carteMere, memoire, memoireDdr4, alimentation, boitier, refroidissement, ssd, ssdSupprime}) {
            em.persist(p);
        }

        complete = configuration("Complète", carteMere, memoire, alimentation, boitier, refroidissement, ssd);
        dejaIncomplete = configuration("Déjà incomplète", carteMere, memoire, alimentation, boitier, refroidissement, ssdSupprime);
        em.flush();
        em.clear();
    }

    @Test
    void sansJetonRefuse401() throws Exception {
        mvc.perform(get("/api/admin/pieces")).andExpect(status().isUnauthorized());
    }

    @Test
    void jetonClientRefuse403() throws Exception {
        mvc.perform(get("/api/admin/pieces").header("Authorization", "Bearer " + jeton("client")))
                .andExpect(status().isForbidden());
    }

    @Test
    void jetonAdminAccepte200() throws Exception {
        mvc.perform(get("/api/admin/pieces").header("Authorization", "Bearer " + jeton("admin")))
                .andExpect(status().isOk());
    }

    @Test
    void prixAvecTroisDecimalesRefuse400() throws Exception {
        // Avant la revue de la PR 10, la base refusait cette valeur et l'API répondait 500
        String corps = """
                {"type": "STOCKAGE", "nom": "SSD faux prix", "prix": 1.999, "idMarque": %d,
                 "typeStockage": "NVME", "capaciteGo": 1000}
                """.formatted(marque.getId());
        mvc.perform(post("/api/admin/pieces").header("Authorization", "Bearer " + jeton("admin"))
                        .contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("2 décimales")));
    }

    @Test
    void modifierIdInconnuRepond404() throws Exception {
        String corps = """
                {"type": "STOCKAGE", "nom": "SSD", "prix": 90, "idMarque": %d, "typeStockage": "NVME", "capaciteGo": 1000}
                """.formatted(marque.getId());
        mvc.perform(put("/api/admin/pieces/999999999").header("Authorization", "Bearer " + jeton("admin"))
                        .contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isNotFound());
    }

    @Test
    void supprimerPieceRendLaConfigIncomplete() throws Exception {
        String admin = "Bearer " + jeton("admin");
        // Seule la configuration complète DEVIENT incomplète : l'autre l'était déjà
        mvc.perform(delete("/api/admin/pieces/" + processeur.getId()).header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nbConfigurationsIncompletes").value(1));
        mvc.perform(get("/api/admin/configs/" + complete.getId()).header("Authorization", admin))
                .andExpect(jsonPath("$.incomplete").value(true));
        // Deuxième suppression de la même pièce : plus rien ne change
        mvc.perform(delete("/api/admin/pieces/" + processeur.getId()).header("Authorization", admin))
                .andExpect(jsonPath("$.nbConfigurationsIncompletes").value(0));
        // Restauration : la configuration redevient complète
        mvc.perform(patch("/api/admin/pieces/" + processeur.getId() + "/restore").header("Authorization", admin))
                .andExpect(status().isOk());
        mvc.perform(get("/api/admin/configs/" + complete.getId()).header("Authorization", admin))
                .andExpect(jsonPath("$.incomplete").value(false));
        mvc.perform(get("/api/admin/configs/" + dejaIncomplete.getId()).header("Authorization", admin))
                .andExpect(jsonPath("$.incomplete").value(true));
    }

    @Test
    void creerConfigCompatibleAcceptee() throws Exception {
        // Mêmes pièces que la configuration « Complète », qui respecte R1 à R8
        mvc.perform(post("/api/admin/configs").header("Authorization", "Bearer " + jeton("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpsConfig("Nouvelle config", complete.getMemoire().getId())))
                .andExpect(status().is2xxSuccessful())
                .andExpect(jsonPath("$.nom").value("Nouvelle config"));
    }

    @Test
    void creerConfigIncompatibleRefuse400() throws Exception {
        // Barrettes DDR4 sur une carte mère DDR5 : règle R2 non respectée
        mvc.perform(post("/api/admin/configs").header("Authorization", "Bearer " + jeton("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpsConfig("Config DDR4", memoireDdr4.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Configuration incompatible")))
                .andExpect(content().string(containsString("Le type de mémoire RAM n'est pas compatible avec la carte mère.")));
    }

    @Test
    void modifierConfigIncompatibleNeChangeRien() throws Exception {
        String admin = "Bearer " + jeton("admin");
        mvc.perform(put("/api/admin/configs/" + complete.getId()).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpsConfig("Complète modifiée", memoireDdr4.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Configuration incompatible")));
        // Refus : la configuration garde son nom et sa mémoire d'origine
        em.clear();
        mvc.perform(get("/api/admin/configs/" + complete.getId()).header("Authorization", admin))
                .andExpect(jsonPath("$.nom").value("Complète"))
                .andExpect(jsonPath("$.idMemoire").value(complete.getMemoire().getId()));
    }

    // ---------------------------------------------------------------------------------------------

    /** Se connecte avec le compte de test du rôle (admin ou client) et renvoie le jeton. */
    private String jeton(String role) throws Exception {
        String reponse = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\": \"%s@smartshop.fr\", \"motDePasse\": \"%s\"}".formatted(role, role)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        // Réponse de la forme {"token":"...", ...} : on découpe le texte, sans lecteur JSON
        int debut = reponse.indexOf("\"token\":\"") + 9;
        return reponse.substring(debut, reponse.indexOf('"', debut));
    }

    private <T extends Piece> T piece(T piece, String nom) {
        piece.setNom(nom);
        piece.setPrix(new BigDecimal("100"));
        piece.setMarque(marque);
        return piece;
    }

    private Stockage stockage(String nom) {
        Stockage s = piece(new Stockage(), nom);
        s.setTypeStockage(TypeStockage.NVME);
        s.setCapaciteGo(1000);
        return s;
    }

    private Configuration configuration(String nom, CarteMere carteMere, Memoire memoire, Alimentation alimentation,
                                        Boitier boitier, Refroidissement refroidissement, Stockage stockage) {
        Configuration c = new Configuration();
        c.setNom(nom);
        c.setUsagePrincipal(UsagePrincipal.BUREAUTIQUE);
        c.setFraisMontage(new BigDecimal("50"));
        c.setProcesseur(processeur);
        c.setCarteMere(carteMere);
        c.setMemoire(memoire);
        c.setAlimentation(alimentation);
        c.setBoitier(boitier);
        c.setRefroidissement(refroidissement);
        c.setStockage(stockage);
        em.persist(c);
        return c;
    }

    /** Corps JSON d'une configuration avec les pièces de « Complète », sauf la mémoire choisie. */
    private String corpsConfig(String nom, Long idMemoire) {
        return """
                {"nom": "%s", "usagePrincipal": "BUREAUTIQUE", "fraisMontage": 50,
                 "idProcesseur": %d, "idCarteMere": %d, "idMemoire": %d, "idAlimentation": %d,
                 "idBoitier": %d, "idRefroidissement": %d, "idStockage": %d}
                """.formatted(nom, processeur.getId(), complete.getCarteMere().getId(), idMemoire,
                complete.getAlimentation().getId(), complete.getBoitier().getId(),
                complete.getRefroidissement().getId(), complete.getStockage().getId());
    }
}
