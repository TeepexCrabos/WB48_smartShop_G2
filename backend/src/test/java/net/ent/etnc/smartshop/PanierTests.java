package net.ent.etnc.smartshop;

import jakarta.persistence.EntityManager;
import jakarta.servlet.Filter;
import net.ent.etnc.smartshop.models.entities.Commande;
import net.ent.etnc.smartshop.models.entities.Configuration;
import net.ent.etnc.smartshop.models.entities.Utilisateur;
import net.ent.etnc.smartshop.models.entities.references.Role;
import net.ent.etnc.smartshop.models.repository.CommandeRepository;
import net.ent.etnc.smartshop.models.services.PrixService;
import net.ent.etnc.smartshop.models.services.ServiceConfiguration;
import net.ent.etnc.smartshop.models.services.ServiceListeSouhait;
import net.ent.etnc.smartshop.models.services.ServiceUtilisateur;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Panier et validation de commande (RG18 à RG22), sur la vraie base PostgreSQL.
 * Volontairement SANS @Transactional : chaque requête ouvre et ferme SA transaction, comme dans l'application lancée.
 * Chaque test a son propre client, effacé à la fin, et remet les pièces comme il les a trouvées.
 */
@SpringBootTest
class PanierTests {

    private static final String EMAIL = "panier.test@mail.fr";

    @Autowired
    private WebApplicationContext contexte;

    @Autowired
    private EntityManager em;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private ServiceUtilisateur serviceUtilisateur;

    @Autowired
    private ServiceConfiguration serviceConfiguration;

    @Autowired
    private PrixService prixService;

    @Autowired
    private CommandeRepository commandeRepository;

    /** Le vrai service, sauf dans le test qui le fait échouer. */
    @MockitoSpyBean
    private ServiceListeSouhait serviceListeSouhait;

    private MockMvc mvc;
    private Utilisateur client;
    private String jeton;
    private Configuration gamer;
    private Configuration bureau;

    @BeforeEach
    void preparer() throws Exception {
        mvc = MockMvcBuilders.webAppContextSetup(contexte)
                .addFilters(contexte.getBean("springSecurityFilterChain", Filter.class)).build();
        client = serviceUtilisateur.create(new Utilisateur("Test", "Panier", EMAIL, "motdepasse", Role.CLIENT));
        jeton = connecter(EMAIL, "motdepasse");
        gamer = config("Gamer 1440p");
        bureau = config("Bureau Essentiel");
    }

    @AfterEach
    void nettoyer() {
        sql("update piece set prix = " + gamer.getCarteGraphique().getPrix() + ", supprime = false where id = "
                + gamer.getCarteGraphique().getId());
        sql("update configuration set supprime = false where id = " + gamer.getId());
        sql("delete from ligne_commande where id_commande in (select id from commande where id_utilisateur = " + client.getId() + ")");
        sql("delete from commande where id_utilisateur = " + client.getId());
        sql("delete from liste_souhaits where id_utilisateur = " + client.getId());
        sql("delete from refresh_token where utilisateur_id = " + client.getId());
        sql("delete from utilisateur where id = " + client.getId());
    }

    @Test
    void parcoursCompletAjouterRetirerValider() throws Exception {
        appeler(HttpMethod.GET, "/api/panier/").andExpect(status().isOk())
                .andExpect(jsonPath("$.lignes", hasSize(0)))
                .andExpect(jsonPath("$.total").value(0));
        appeler(HttpMethod.POST, "/api/liste-souhaits/" + gamer.getId() + "/").andExpect(status().isOk());
        appeler(HttpMethod.POST, "/api/liste-souhaits/" + bureau.getId() + "/").andExpect(status().isOk());

        ajouter(gamer).andExpect(status().isOk());
        double totalDeux = prixService.prixActuel(gamer).add(prixService.prixActuel(bureau)).doubleValue();
        ajouter(bureau).andExpect(jsonPath("$.lignes", hasSize(2))).andExpect(jsonPath("$.total").value(totalDeux));
        appeler(HttpMethod.DELETE, "/api/panier/" + bureau.getId() + "/").andExpect(status().isOk())
                .andExpect(jsonPath("$.lignes", hasSize(1)));

        valider().andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.dateValidation").value(LocalDate.now().toString()))
                .andExpect(jsonPath("$.lignes", hasSize(1)))
                .andExpect(jsonPath("$.lignes[0].nomConfiguration").value("Gamer 1440p"))
                .andExpect(jsonPath("$.total").value(prixService.prixActuel(gamer).doubleValue()));

        // nouveau panier vide, commande dans l'historique, et seule la config achetée quitte les souhaits
        appeler(HttpMethod.GET, "/api/panier/").andExpect(jsonPath("$.lignes", hasSize(0)));
        appeler(HttpMethod.GET, "/api/commandes/").andExpect(jsonPath("$", hasSize(1)));
        appeler(HttpMethod.GET, "/api/liste-souhaits/").andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nom").value("Bureau Essentiel"));
    }

    @Test
    void ajouterDeuxFoisNeDupliquePas() throws Exception {
        ajouter(gamer);
        ajouter(gamer).andExpect(status().isOk()).andExpect(jsonPath("$.lignes", hasSize(1)));
        assertThat(compter("ligne_commande l join commande c on c.id = l.id_commande where c.id_utilisateur = ")).isEqualTo(1);
    }

    @Test
    void unSeulPanierParClientMemeEnBase() throws Exception {
        ajouter(gamer);
        ajouter(bureau);
        assertThat(compter("commande where id_utilisateur = ")).isEqualTo(1);
        // Même si le code se trompait, l'index unique partiel refuse un deuxième panier (RG18)
        assertThatThrownBy(() -> commandeRepository.save(new Commande(client)))
                .isInstanceOf(DataIntegrityViolationException.class);

        // après la validation, un nouveau panier est permis
        valider().andExpect(status().isOk());
        ajouter(gamer).andExpect(status().isOk());
        valider().andExpect(status().isOk());
        assertThat(compter("commande where id_utilisateur = ")).isEqualTo(2);
    }

    @Test
    void configurationIncompleteRefuseeALAjoutEtALaValidation() throws Exception {
        String message = "La configuration Gamer 1440p est incomplète : une de ses pièces n'est plus disponible";
        ajouter(bureau);
        ajouter(gamer);
        sql("update piece set supprime = true where id = " + gamer.getCarteGraphique().getId());

        // elle reste dans le panier, marquée incomplète (RG16), et bloque la validation (RG21)
        appeler(HttpMethod.GET, "/api/panier/").andExpect(jsonPath("$.lignes", hasSize(2)))
                .andExpect(jsonPath("$.lignes[?(@.nom == 'Gamer 1440p')].incomplete").value(true));
        valider().andExpect(status().isConflict()).andExpect(content().string(message));
        assertThat(compter("commande where statut = 'PANIER' and id_utilisateur = ")).isEqualTo(1);

        appeler(HttpMethod.DELETE, "/api/panier/" + gamer.getId() + "/").andExpect(jsonPath("$.lignes", hasSize(1)));
        ajouter(gamer).andExpect(status().isConflict()).andExpect(content().string(message));
        valider().andExpect(status().isOk());
    }

    @Test
    void configurationRetireeDuCatalogueBloqueLaValidation() throws Exception {
        ajouter(gamer);
        sql("update configuration set supprime = true where id = " + gamer.getId());

        appeler(HttpMethod.GET, "/api/panier/").andExpect(jsonPath("$.lignes[0].incomplete").value(true));
        valider().andExpect(status().isConflict())
                .andExpect(content().string("La configuration Gamer 1440p n'est plus en vente : retirez-la du panier"));
    }

    @Test
    void prixActuelDansLePanierPuisFigeApresLaValidation() throws Exception {
        ajouter(gamer);
        changerPrixCarteGraphique("100.00");
        BigDecimal prix = prixService.prixActuel(config("Gamer 1440p"));
        appeler(HttpMethod.GET, "/api/panier/").andExpect(jsonPath("$.total").value(prix.doubleValue()));
        valider().andExpect(jsonPath("$.total").value(prix.doubleValue()));

        changerPrixCarteGraphique("900.00");
        assertThat(prixService.prixActuel(config("Gamer 1440p"))).isGreaterThan(prix);
        appeler(HttpMethod.GET, "/api/commandes/").andExpect(jsonPath("$[0].total").value(prix.doubleValue()))
                .andExpect(jsonPath("$[0].lignes[0].prixUnitairePaye").value(prix.doubleValue()));
    }

    @Test
    void erreurPendantLaValidationAnnuleTout() throws Exception {
        ajouter(gamer);
        doThrow(new IllegalStateException("panne simulée")).when(serviceListeSouhait).retirerConfigurations(any(), any());

        valider().andExpect(status().isInternalServerError());

        assertThat(compter("commande where statut = 'PANIER' and date_validation is null and id_utilisateur = ")).isEqualTo(1);
        assertThat(compter("ligne_commande l join commande c on c.id = l.id_commande"
                + " where l.prix_unitaire_paye is null and c.id_utilisateur = ")).isEqualTo(1);
    }

    @Test
    void doubleClicSurValiderNeFaitQuUneCommande() throws Exception {
        ajouter(gamer);
        assertThat(cliquerEnMemeTemps(2, this::valider)).containsExactlyInAnyOrder(200, 409);
        assertThat(compter("commande where id_utilisateur = ")).isEqualTo(1);
    }

    /** Sans panier au départ : aucun clic ne doit recevoir d'erreur (revue de la PR 23). */
    @RepeatedTest(3)
    void premiersAjoutsEnMemeTempsSansErreur() throws Exception {
        assertThat(cliquerEnMemeTemps(4, () -> ajouter(gamer))).containsOnly(200);
        assertThat(compter("commande where id_utilisateur = ")).isEqualTo(1);
        appeler(HttpMethod.GET, "/api/panier/").andExpect(jsonPath("$.lignes", hasSize(1)));
    }

    @Test
    void refusClairs() throws Exception {
        valider().andExpect(status().isConflict()).andExpect(content().string("Votre panier est vide"));
        appeler(HttpMethod.POST, "/api/panier/999999/").andExpect(status().isNotFound());
        appeler(HttpMethod.DELETE, "/api/panier/999999/").andExpect(status().isOk());

        // panier vidé à la main : la commande existe encore, mais elle n'a plus de ligne
        ajouter(gamer);
        appeler(HttpMethod.DELETE, "/api/panier/" + gamer.getId() + "/");
        valider().andExpect(status().isConflict());

        mvc.perform(post("/api/panier/valider/")).andExpect(status().isUnauthorized());
    }

    @Test
    void chaqueClientASonPanierEtLAdminAussi() throws Exception {
        ajouter(gamer);
        jeton = connecter("admin@smartshop.fr", "admin");
        appeler(HttpMethod.GET, "/api/panier/").andExpect(status().isOk()).andExpect(jsonPath("$.lignes", hasSize(0)));
    }

    // ---------------------------------------------------------------------------------------------

    /** Envoie la même demande plusieurs fois en parallèle et renvoie les statuts HTTP reçus. */
    private List<Integer> cliquerEnMemeTemps(int nbClics, Callable<ResultActions> demande) {
        // un fil par clic : sinon, sur un PC avec peu de cœurs, les clics passeraient l'un après l'autre
        try (ExecutorService fils = Executors.newFixedThreadPool(nbClics)) {
            List<CompletableFuture<Integer>> clics = Stream.generate(() -> CompletableFuture.supplyAsync(() -> {
                try {
                    return demande.call().andReturn().getResponse().getStatus();
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }, fils)).limit(nbClics).toList();
            return clics.stream().map(CompletableFuture::join).toList();
        }
    }

    private ResultActions appeler(HttpMethod methode, String adresse) throws Exception {
        return mvc.perform(request(methode, adresse).header("Authorization", "Bearer " + jeton));
    }

    private ResultActions ajouter(Configuration configuration) throws Exception {
        return appeler(HttpMethod.POST, "/api/panier/" + configuration.getId() + "/");
    }

    private ResultActions valider() throws Exception {
        return appeler(HttpMethod.POST, "/api/panier/valider/");
    }

    private String connecter(String login, String motDePasse) throws Exception {
        String reponse = mvc.perform(post("/api/auth/login/").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\": \"%s\", \"motDePasse\": \"%s\"}".formatted(login, motDePasse)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        // Réponse de la forme {"token":"...", ...} : on découpe le texte, sans lecteur JSON
        int debut = reponse.indexOf("\"token\":\"") + 9;
        return reponse.substring(debut, reponse.indexOf('"', debut));
    }

    private Configuration config(String nom) {
        return serviceConfiguration.rechercher(null, null, PageRequest.of(0, 100)).stream()
                .filter(c -> c.getNom().equals(nom)).findFirst().orElseThrow();
    }

    private void changerPrixCarteGraphique(String prix) {
        sql("update piece set prix = " + prix + " where id = " + gamer.getCarteGraphique().getId());
    }

    private void sql(String requete) {
        transaction.executeWithoutResult(statut -> em.createNativeQuery(requete).executeUpdate());
    }

    /** Nombre de lignes en base pour le client du test (son id est ajouté à la fin). */
    private long compter(String table) {
        return ((Number) em.createNativeQuery("select count(*) from " + table + client.getId()).getSingleResult()).longValue();
    }
}
