package net.ent.etnc.smartshop.models.controller;

import jakarta.validation.Valid;
import net.ent.etnc.smartshop.dtos.admin.*;
import net.ent.etnc.smartshop.models.entities.references.Role;
import net.ent.etnc.smartshop.security.RoleRequis;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * API d'administration : /api/admin, réservée au rôle ADMIN (sans jeton : 401 ; avec un jeton client : 403).
 * <p>
 * Suppressions logiques (RG10) : DELETE remplit la colonne supprime, PATCH /{id}/restore la vide.
 */
@RequestMapping("/api/admin")
public interface ControllerAdmin {

    // ---------------------------------------------------------------------------------------------
    // Référentiels (listes déroulantes du formulaire, RG6)
    // ---------------------------------------------------------------------------------------------

    /** GET /api/admin/marques : 200 et [{id, libelle}], triées par nom. */
    @RoleRequis(Role.ADMIN)
    @GetMapping({"/marques", "/marques/"})
    ResponseEntity<List<ReferenceDto>> marques();

    /** GET /api/admin/sockets : 200 et [{id, libelle}], triés par libellé. */
    @RoleRequis(Role.ADMIN)
    @GetMapping({"/sockets", "/sockets/"})
    ResponseEntity<List<ReferenceDto>> sockets();

    // ---------------------------------------------------------------------------------------------
    // Pièces
    // ---------------------------------------------------------------------------------------------

    /** GET /api/admin/pieces : 200 et toutes les pièces, supprimées comprises (champ supprime). */
    @RoleRequis(Role.ADMIN)
    @GetMapping({"/pieces", "/pieces/"})
    ResponseEntity<List<PieceAdminDto>> pieces();

    /** GET /api/admin/pieces/{id} : 200, ou 404 si l'id n'existe pas. */
    @RoleRequis(Role.ADMIN)
    @GetMapping({"/pieces/{id}", "/pieces/{id}/"})
    ResponseEntity<PieceAdminDto> piece(@PathVariable("id") Long id);

    /**
     * POST /api/admin/pieces
     *
     * @param dto type, champs communs et champs du type
     * @return 201 et la pièce créée ; 400 si un champ manque ou est invalide (message lisible)
     */
    @RoleRequis(Role.ADMIN)
    @PostMapping({"/pieces", "/pieces/"})
    ResponseEntity<PieceAdminDto> creerPiece(@Valid @RequestBody PieceAdminDto dto);

    /**
     * PUT /api/admin/pieces/{id} : remplace tous les champs (le type ne change pas).
     *
     * @return 200 et la pièce modifiée ; 400 si invalide ou si le type change ; 404 si l'id n'existe pas
     */
    @RoleRequis(Role.ADMIN)
    @PutMapping({"/pieces/{id}", "/pieces/{id}/"})
    ResponseEntity<PieceAdminDto> modifierPiece(@PathVariable("id") Long id, @Valid @RequestBody PieceAdminDto dto);

    /**
     * DELETE /api/admin/pieces/{id} : suppression logique.
     *
     * @return 200 et {idPiece, nbConfigurationsIncompletes} (le front prévient l'admin), ou 404
     */
    @RoleRequis(Role.ADMIN)
    @DeleteMapping({"/pieces/{id}", "/pieces/{id}/"})
    ResponseEntity<SuppressionPieceDto> supprimerPiece(@PathVariable("id") Long id);

    /** PATCH /api/admin/pieces/{id}/restore : 200 et la pièce restaurée, ou 404. */
    @RoleRequis(Role.ADMIN)
    @PatchMapping({"/pieces/{id}/restore", "/pieces/{id}/restore/"})
    ResponseEntity<PieceAdminDto> restaurerPiece(@PathVariable("id") Long id);

    // ---------------------------------------------------------------------------------------------
    // Configurations
    // ---------------------------------------------------------------------------------------------

    /** GET /api/admin/configs : 200 et toutes les configurations, avec prixTotal, incomplete et supprime. */
    @RoleRequis(Role.ADMIN)
    @GetMapping({"/configs", "/configs/"})
    ResponseEntity<List<ConfigAdminDto>> configurations();

    /** GET /api/admin/configs/{id} : 200, ou 404. */
    @RoleRequis(Role.ADMIN)
    @GetMapping({"/configs/{id}", "/configs/{id}/"})
    ResponseEntity<ConfigAdminDto> configuration(@PathVariable("id") Long id);

    /**
     * POST /api/admin/configs
     *
     * @param dto champs de la configuration et ids des 8 pièces (carte graphique facultative)
     * @return 201 et la configuration créée ; 400 si une pièce manque, n'a pas le bon type, est supprimée,
     * si la promotion est incohérente (et, quand le service de MICUCCI sera branché, si R1 à R8 ne passent pas)
     */
    @RoleRequis(Role.ADMIN)
    @PostMapping({"/configs", "/configs/"})
    ResponseEntity<ConfigAdminDto> creerConfiguration(@Valid @RequestBody ConfigAdminDto dto);

    /** PUT /api/admin/configs/{id} : 200 et la configuration modifiée ; 400 comme pour POST ; 404 si l'id n'existe pas. */
    @RoleRequis(Role.ADMIN)
    @PutMapping({"/configs/{id}", "/configs/{id}/"})
    ResponseEntity<ConfigAdminDto> modifierConfiguration(@PathVariable("id") Long id, @Valid @RequestBody ConfigAdminDto dto);

    /** DELETE /api/admin/configs/{id} : suppression logique, 204, ou 404. */
    @RoleRequis(Role.ADMIN)
    @DeleteMapping({"/configs/{id}", "/configs/{id}/"})
    ResponseEntity<Void> supprimerConfiguration(@PathVariable("id") Long id);

    /** PATCH /api/admin/configs/{id}/restore : 200 et la configuration restaurée, ou 404. */
    @RoleRequis(Role.ADMIN)
    @PatchMapping({"/configs/{id}/restore", "/configs/{id}/restore/"})
    ResponseEntity<ConfigAdminDto> restaurerConfiguration(@PathVariable("id") Long id);

    // ---------------------------------------------------------------------------------------------
    // Commandes et utilisateurs
    // ---------------------------------------------------------------------------------------------

    /** GET /api/admin/commandes : 200 et les commandes validées (client, date, lignes et prix payés, total). */
    @RoleRequis(Role.ADMIN)
    @GetMapping({"/commandes", "/commandes/"})
    ResponseEntity<List<CommandeAdminDto>> commandes();

    /** GET /api/admin/utilisateurs : 200 et les comptes, sans mot de passe. */
    @RoleRequis(Role.ADMIN)
    @GetMapping({"/utilisateurs", "/utilisateurs/"})
    ResponseEntity<List<UtilisateurAdminDto>> utilisateurs();

    /**
     * PATCH /api/admin/utilisateurs/{id}/actif : désactive ou réactive un compte (RG3).
     * Pas de DELETE sur les utilisateurs : l'e-mail resterait pris et la personne ne pourrait plus se réinscrire.
     *
     * @param dto            actif : vrai ou faux
     * @param authentication administrateur connecté (fourni par Spring Security)
     * @return 200 et le compte ; 400 si actif manque ou si l'administrateur vise son propre compte ; 404 si l'id n'existe pas
     */
    @RoleRequis(Role.ADMIN)
    @PatchMapping({"/utilisateurs/{id}/actif", "/utilisateurs/{id}/actif/"})
    ResponseEntity<UtilisateurAdminDto> changerActif(@PathVariable("id") Long id, @Valid @RequestBody ActifDto dto,
                                                     Authentication authentication);
}
