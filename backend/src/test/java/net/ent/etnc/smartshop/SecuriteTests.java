package net.ent.etnc.smartshop;

import jakarta.persistence.EntityManager;
import jakarta.servlet.Filter;
import jakarta.servlet.http.Cookie;
import net.ent.etnc.smartshop.models.entities.Utilisateur;
import net.ent.etnc.smartshop.models.entities.references.Role;
import net.ent.etnc.smartshop.models.services.ServiceUtilisateur;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Inscription, connexion et droits d'accès, avec le vrai filtre de sécurité sur la vraie base PostgreSQL.
 * Transactional : chaque test crée ses données, puis tout est annulé.
 */
@SpringBootTest
@Transactional
class SecuriteTests {

    private static final String EMAIL = "lea.test@mail.fr";
    private static final String MOT_DE_PASSE = "motdepasse";

    @Autowired
    private WebApplicationContext contexte;

    @Autowired
    private EntityManager em;

    @Autowired
    private ServiceUtilisateur serviceUtilisateur;

    private MockMvc mvc;

    @BeforeEach
    void preparer() {
        mvc = MockMvcBuilders.webAppContextSetup(contexte)
                .addFilters(contexte.getBean("springSecurityFilterChain", Filter.class)).build();
    }

    // --- Inscription ---

    @Test
    void inscriptionCreeUnClientActif() throws Exception {
        inscrire("Durand", "Léa", "Lea.Test@Mail.fr", MOT_DE_PASSE)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.prenom").value("Léa"))
                .andExpect(jsonPath("$.role").value("CLIENT"))
                .andExpect(content().string(not(containsString(MOT_DE_PASSE))));
        Utilisateur u = serviceUtilisateur.findByLogin(EMAIL).orElseThrow();
        assertEquals(EMAIL, u.getEmail());
        assertTrue(u.isActif());
        assertTrue(u.getMotDePasse().startsWith("{bcrypt}"), "le mot de passe doit être haché");

        connecter(EMAIL, MOT_DE_PASSE).andExpect(status().isOk())
                .andExpect(jsonPath("$.prenom").value("Léa"))
                .andExpect(jsonPath("$.role").value("CLIENT"));
    }

    @Test
    void emailDejaPrisRefuse409MemeEnMajuscules() throws Exception {
        inscrire("Durand", "Léa", EMAIL, MOT_DE_PASSE).andExpect(status().isCreated());
        inscrire("Autre", "Personne", "LEA.TEST@mail.fr", MOT_DE_PASSE)
                .andExpect(status().isConflict())
                .andExpect(content().string("Cet e-mail est déjà utilisé"));
    }

    // séparateur | : les messages contiennent des apostrophes
    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"', textBlock = """
            ""     | Léa | lea.test@mail.fr | motdepasse | Le nom est obligatoire
            Durand | " " | lea.test@mail.fr | motdepasse | Le prénom est obligatoire
            Durand | Léa | pas-un-email     | motdepasse | L'e-mail n'est pas valide
            Durand | Léa | lea.test@mail.fr | 1234567    | Le mot de passe fait 8 caractères au moins
            """)
    void champInvalideRefuse400(String nom, String prenom, String email, String motDePasse, String message) throws Exception {
        inscrire(nom, prenom, email, motDePasse).andExpect(status().isBadRequest())
                .andExpect(content().string(containsString(message)));
    }

    @Test
    void motDePasseTropLongPourBCryptRefuse400() throws Exception {
        // 40 caractères, mais 80 octets
        inscrire("Durand", "Léa", EMAIL, "é".repeat(40)).andExpect(status().isBadRequest());
    }

    @Test
    void inscriptionNePeutPasDemanderLeRoleAdmin() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"nom": "Durand", "prenom": "Léa", "email": "%s", "motDePasse": "%s", "role": "ADMIN"}
                """.formatted(EMAIL, MOT_DE_PASSE)))
                .andExpect(status().isCreated());
        assertEquals(Role.CLIENT, serviceUtilisateur.findByLogin(EMAIL).orElseThrow().getRole());
    }

    @Test
    void espacesAutourDeLEmailIgnores() throws Exception {
        inscrire("Durand", "Léa", "  " + EMAIL + " ", MOT_DE_PASSE).andExpect(status().isCreated())
                .andExpect(jsonPath("$.login").value(EMAIL));
    }

    // --- Compte désactivé (RG3) ---

    @Test
    void adminDesactivePuisReactiveUnCompte() throws Exception {
        inscrire("Durand", "Léa", EMAIL, MOT_DE_PASSE).andExpect(status().isCreated());
        String route = "/api/admin/utilisateurs/" + serviceUtilisateur.findByLogin(EMAIL).orElseThrow().getId() + "/actif";
        String admin = jeton("admin");

        changerActif(route, admin, "{\"actif\": false}").andExpect(status().isOk())
                .andExpect(jsonPath("$.actif").value(false));
        connecter(EMAIL, MOT_DE_PASSE).andExpect(status().isUnauthorized());

        changerActif(route, admin, "{\"actif\": true}").andExpect(status().isOk())
                .andExpect(jsonPath("$.actif").value(true));
        connecter(EMAIL, MOT_DE_PASSE).andExpect(status().isOk());
    }

    @Test
    void changerActifRefuseLesDemandesInvalides() throws Exception {
        String admin = jeton("admin");
        Long idAdmin = serviceUtilisateur.findByLogin("admin@smartshop.fr").orElseThrow().getId();
        String route = "/api/admin/utilisateurs/" + idAdmin + "/actif";

        // son propre compte, champ oublié, id inconnu, puis un client qui essaie
        changerActif(route, admin, "{\"actif\": false}").andExpect(status().isBadRequest())
                .andExpect(content().string("Vous ne pouvez pas désactiver votre propre compte"));
        changerActif(route, admin, "{}").andExpect(status().isBadRequest());
        changerActif("/api/admin/utilisateurs/999999999/actif", admin, "{\"actif\": false}").andExpect(status().isNotFound());
        changerActif(route, jeton("client"), "{\"actif\": false}").andExpect(status().isForbidden());
    }

    @Test
    void compteDesactiveNePeutPlusSeConnecterNiUtiliserSonJeton() throws Exception {
        inscrire("Durand", "Léa", EMAIL, MOT_DE_PASSE).andExpect(status().isCreated());
        MockHttpServletResponse login = connecter(EMAIL, MOT_DE_PASSE).andReturn().getResponse();
        String jeton = login.getHeader("Authorization");
        mvc.perform(get("/api/auth/me").header("Authorization", jeton)).andExpect(status().isOk())
                .andExpect(jsonPath("$.prenom").value("Léa"));

        serviceUtilisateur.findByLogin(EMAIL).orElseThrow().setActif(false);
        em.flush();

        connecter(EMAIL, MOT_DE_PASSE).andExpect(status().isUnauthorized())
                .andExpect(content().string(containsString("désactivé")));
        mvc.perform(get("/api/auth/me").header("Authorization", jeton)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/refresh").cookie(login.getCookie("refresh_token")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void mauvaisMotDePasseRefuse401() throws Exception {
        connecter("client@smartshop.fr", "faux").andExpect(status().isUnauthorized())
                .andExpect(content().string("Identifiants invalides"));
    }

    // --- Refresh et logout (modèle Refresh Token ETNC) ---

    @Test
    void refreshDonneUnNouveauJetonPuisLogoutFermeLaSession() throws Exception {
        Cookie premier = connecter("client@smartshop.fr", "client").andReturn().getResponse().getCookie("refresh_token");
        assertNotNull(premier);
        assertTrue(premier.isHttpOnly());

        Cookie deuxieme = mvc.perform(post("/api/auth/refresh").cookie(premier))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.prenom").value("Client"))
                .andReturn().getResponse().getCookie("refresh_token");
        assertNotNull(deuxieme);
        assertNotEquals(premier.getValue(), deuxieme.getValue());

        mvc.perform(post("/api/auth/logout").cookie(deuxieme)).andExpect(status().isNoContent());
        // la révocation est un UPDATE direct en base : on vide le cache d'Hibernate pour la voir
        em.clear();
        mvc.perform(post("/api/auth/refresh").cookie(deuxieme)).andExpect(status().isUnauthorized());
    }

    // --- Droits d'accès ---

    @ParameterizedTest
    @ValueSource(strings = {"/api/liste-souhaits", "/api/panier", "/api/commandes"})
    void espaceClientOuvertAuClientEtALAdmin(String route) throws Exception {
        mvc.perform(get(route)).andExpect(status().isUnauthorized());
        for (String role : new String[]{"client", "admin"}) {
            // Les controllers de ces routes ne sont pas encore écrits : on vérifie seulement que la sécurité laisse passer
            int statut = mvc.perform(get(route).header("Authorization", jeton(role))).andReturn().getResponse().getStatus();
            assertTrue(statut != 401 && statut != 403, role + " refusé sur " + route + " : " + statut);
        }
    }

    @Test
    void administrationReserveeALAdmin() throws Exception {
        String route = "/api/admin/utilisateurs";
        mvc.perform(get(route)).andExpect(status().isUnauthorized());
        mvc.perform(get(route).header("Authorization", jeton("client"))).andExpect(status().isForbidden());
        mvc.perform(get(route).header("Authorization", jeton("admin"))).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].email", hasItem("client@smartshop.fr")))
                .andExpect(jsonPath("$[0].actif").value(true))
                .andExpect(content().string(not(containsString("bcrypt"))));
    }

    @Test
    void chatbotEtBoutiqueOuvertsSansCompte() throws Exception {
        mvc.perform(get("/api/configs")).andExpect(status().isOk());
        int statut = mvc.perform(get("/api/chat")).andReturn().getResponse().getStatus();
        assertTrue(statut != 401 && statut != 403, "chatbot refusé : " + statut);
    }

    // ---------------------------------------------------------------------------------------------

    private ResultActions inscrire(String nom, String prenom, String email, String motDePasse) throws Exception {
        return mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"nom": "%s", "prenom": "%s", "email": "%s", "motDePasse": "%s"}
                """.formatted(nom, prenom, email, motDePasse)));
    }

    private ResultActions changerActif(String route, String jeton, String corps) throws Exception {
        return mvc.perform(patch(route).header("Authorization", jeton)
                .contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions connecter(String login, String motDePasse) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"login\": \"%s\", \"motDePasse\": \"%s\"}".formatted(login, motDePasse)));
    }

    /** En-tête Authorization du compte de test du rôle (admin ou client). */
    private String jeton(String role) throws Exception {
        return connecter(role + "@smartshop.fr", role).andExpect(status().isOk())
                .andReturn().getResponse().getHeader("Authorization");
    }
}
