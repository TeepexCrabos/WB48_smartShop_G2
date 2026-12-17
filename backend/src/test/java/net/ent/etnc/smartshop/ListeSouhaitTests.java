package net.ent.etnc.smartshop;

import jakarta.persistence.EntityManager;
import jakarta.servlet.Filter;
import net.ent.etnc.smartshop.models.entities.Configuration;
import net.ent.etnc.smartshop.models.services.ServiceConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Routes et sécurité de la liste de souhaits et de l'historique, avec le vrai filtre JWT et la vraie base PostgreSQL.
 * La logique des services est testée à part, sans base (ServiceListeSouhaitImplTest, ServiceCommandeImplTest).
 * Transactional : chaque test crée ses données, puis tout est annulé.
 */
@SpringBootTest
@Transactional
class ListeSouhaitTests {

    @Autowired
    private WebApplicationContext contexte;

    @Autowired
    private EntityManager em;

    @Autowired
    private ServiceConfiguration serviceConfiguration;

    private MockMvc mvc;
    private String client;
    private String admin;

    @BeforeEach
    void preparer() throws Exception {
        mvc = MockMvcBuilders.webAppContextSetup(contexte)
                .addFilters(contexte.getBean("springSecurityFilterChain", Filter.class)).build();
        client = connecter("client@smartshop.fr", "client");
        admin = connecter("admin@smartshop.fr", "admin");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/liste-souhaits/", "/api/commandes/"})
    void jetonObligatoireEtAdminAccepte(String adresse) throws Exception {
        mvc.perform(get(adresse)).andExpect(status().isUnauthorized());
        appeler(HttpMethod.GET, adresse, client).andExpect(status().isOk());
        // l'admin a aussi les droits du client (RG2)
        appeler(HttpMethod.GET, adresse, admin).andExpect(status().isOk());
    }

    @Test
    void chacunSaListeSansDoublonEtTrieeParNom() throws Exception {
        ajouter("Gamer 1440p").andExpect(status().isOk());
        ajouter("Bureau Essentiel").andExpect(status().isOk());
        ajouter("Gamer 1440p").andExpect(status().isOk());

        lister(client).andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].nom").value("Bureau Essentiel"))
                .andExpect(jsonPath("$[1].nom").value("Gamer 1440p"));
        lister(admin).andExpect(jsonPath("$", hasSize(0)));

        // l'admin retire la même configuration de SA liste : celle du client ne bouge pas
        appeler(HttpMethod.DELETE, adresse("Gamer 1440p"), admin).andExpect(status().isNoContent());
        lister(client).andExpect(jsonPath("$", hasSize(2)));
        appeler(HttpMethod.DELETE, adresse("Gamer 1440p"), client).andExpect(status().isNoContent());
        lister(client).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void configurationSupprimeeCacheeMaisIncompleteGardee() throws Exception {
        ajouter("Gamer 1440p");
        ajouter("Bureau Essentiel");
        config("Bureau Essentiel").getStockage().setSupprime(true);
        config("Gamer 1440p").setSupprime(true);
        em.flush();
        em.clear();

        lister(client).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nom").value("Bureau Essentiel"))
                .andExpect(jsonPath("$[0].incomplete").value(true));
    }

    // ---------------------------------------------------------------------------------------------

    private ResultActions appeler(HttpMethod methode, String adresse, String jeton) throws Exception {
        return mvc.perform(request(methode, adresse).header("Authorization", "Bearer " + jeton));
    }

    private ResultActions lister(String jeton) throws Exception {
        return appeler(HttpMethod.GET, "/api/liste-souhaits/", jeton).andExpect(status().isOk());
    }

    private ResultActions ajouter(String nom) throws Exception {
        return appeler(HttpMethod.POST, adresse(nom), client);
    }

    private String adresse(String nom) {
        return "/api/liste-souhaits/" + config(nom).getId() + "/";
    }

    private Configuration config(String nom) {
        return serviceConfiguration.rechercher(null, null, PageRequest.of(0, 100)).stream()
                .filter(c -> c.getNom().equals(nom)).findFirst().orElseThrow();
    }

    private String connecter(String login, String motDePasse) throws Exception {
        String reponse = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\": \"%s\", \"motDePasse\": \"%s\"}".formatted(login, motDePasse)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        // Réponse de la forme {"token":"...", ...} : on découpe le texte, sans lecteur JSON
        int debut = reponse.indexOf("\"token\":\"") + 9;
        return reponse.substring(debut, reponse.indexOf('"', debut));
    }
}
