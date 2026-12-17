package net.ent.etnc.smartshop;

import jakarta.servlet.Filter;
import net.ent.etnc.smartshop.models.entities.Configuration;
import net.ent.etnc.smartshop.models.repository.ConfigurationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Annulation d'une modification refusée par les règles R1 à R8, vérifiée en base.
 *
 * Volontairement SANS @Transactional (contrairement à AdminTests) : avec @Transactional, le test ouvre
 * sa propre transaction et le service la rejoint, donc l'annulation du service n'est jamais vraiment jouée.
 * Ici, le service ouvre et annule SA transaction, comme dans l'application lancée.
 * Le test ne modifie rien en base quand le code est juste : il utilise les données de départ (InitData).
 * (Revue de la PR 14, point 1.)
 */
@SpringBootTest
class AdminAnnulationTests {

    @Autowired
    private WebApplicationContext contexte;

    @Autowired
    private ConfigurationRepository configurationRepository;

    @Test
    void modifierConfigIncompatibleNeChangeRienEnBase() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(contexte)
                .addFilters(contexte.getBean("springSecurityFilterChain", Filter.class)).build();
        String jeton = "Bearer " + jetonAdmin(mvc);

        // « Gamer 1440p » (DDR5) des données de départ ; on lui met la RAM DDR4 de « Bureau Essentiel »
        Configuration c = configurationParNom("Gamer 1440p");
        Long idMemoireDdr4 = configurationParNom("Bureau Essentiel").getMemoire().getId();
        String corps = """
                {"nom": "Gamer 1440p CASSE", "usagePrincipal": "JEU", "fraisMontage": 79,
                 "idProcesseur": %d, "idCarteMere": %d, "idMemoire": %d, "idCarteGraphique": %d,
                 "idAlimentation": %d, "idBoitier": %d, "idRefroidissement": %d, "idStockage": %d}
                """.formatted(c.getProcesseur().getId(), c.getCarteMere().getId(), idMemoireDdr4,
                c.getCarteGraphique().getId(), c.getAlimentation().getId(), c.getBoitier().getId(),
                c.getRefroidissement().getId(), c.getStockage().getId());

        mvc.perform(put("/api/admin/configs/" + c.getId()).header("Authorization", jeton)
                        .contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isBadRequest());

        // Refus : en base, la configuration garde son nom et sa mémoire d'origine
        mvc.perform(get("/api/admin/configs/" + c.getId()).header("Authorization", jeton))
                .andExpect(jsonPath("$.nom").value("Gamer 1440p"))
                .andExpect(jsonPath("$.idMemoire").value(c.getMemoire().getId()));
    }

    // ---------------------------------------------------------------------------------------------

    private Configuration configurationParNom(String nom) {
        return configurationRepository.findAll().stream()
                .filter(x -> x.getNom().equals(nom))
                .findFirst().orElseThrow();
    }

    /** Se connecte avec le compte admin de test et renvoie le jeton. */
    private String jetonAdmin(MockMvc mvc) throws Exception {
        String reponse = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\": \"admin@smartshop.fr\", \"motDePasse\": \"admin\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        // Réponse de la forme {"token":"...", ...} : on découpe le texte, sans lecteur JSON
        int debut = reponse.indexOf("\"token\":\"") + 9;
        return reponse.substring(debut, reponse.indexOf('"', debut));
    }
}
