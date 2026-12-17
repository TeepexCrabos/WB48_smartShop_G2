package net.ent.etnc.smartshop.models.services;

import net.ent.etnc.smartshop.dtos.admin.*;
import net.ent.etnc.smartshop.models.services.exception.ServiceException;

import java.util.List;
import java.util.Optional;

/**
 * Règles de l'administration (/api/admin) : pièces, configurations, commandes et utilisateurs.
 * Réservé au rôle ADMIN (contrôlé par le controller).
 */
public interface ServiceAdministration {

    /** @return toutes les marques, triées par nom */
    List<ReferenceDto> marques();

    /** @return tous les sockets, triés par libellé */
    List<ReferenceDto> sockets();

    /** @return toutes les pièces, supprimées comprises (l'administrateur peut les restaurer) */
    List<PieceAdminDto> pieces();

    Optional<PieceAdminDto> piece(Long id);

    /** @throws ServiceException si un champ du type manque, ou une marque ou un socket est inconnu */
    PieceAdminDto creerPiece(PieceAdminDto dto);

    /**
     * @return la pièce modifiée, ou vide si la pièce n'existe pas
     * @throws ServiceException si un champ est invalide, ou si on tente de changer son type
     */
    Optional<PieceAdminDto> modifierPiece(Long id, PieceAdminDto dto);

    /**
     * Suppression logique (RG10) : les configurations qui l'utilisent deviennent incomplètes (RG16).
     *
     * @return le nombre de configurations devenues incomplètes, ou vide si la pièce n'existe pas
     */
    Optional<SuppressionPieceDto> supprimerPiece(Long id);

    Optional<PieceAdminDto> restaurerPiece(Long id);

    /** @return toutes les configurations, supprimées et incomplètes comprises */
    List<ConfigAdminDto> configurations();

    Optional<ConfigAdminDto> configuration(Long id);

    /** @throws ServiceException si une pièce manque, n'a pas le bon type, est supprimée, ou si la promotion est incohérente */
    ConfigAdminDto creerConfiguration(ConfigAdminDto dto);

    /**
     * @return la configuration modifiée, ou vide si elle n'existe pas
     * @throws ServiceException comme pour la création
     */
    Optional<ConfigAdminDto> modifierConfiguration(Long id, ConfigAdminDto dto);

    /** @return vrai si la configuration existait */
    boolean supprimerConfiguration(Long id);

    Optional<ConfigAdminDto> restaurerConfiguration(Long id);

    /** @return les commandes validées, les plus récentes d'abord */
    List<CommandeAdminDto> commandesValidees();

    /** @return tous les utilisateurs, sans mot de passe */
    List<UtilisateurAdminDto> utilisateurs();

    /**
     * Désactive ou réactive un compte (RG3). Un compte désactivé est refusé partout, même avec un jeton déjà donné.
     *
     * @param loginAdmin e-mail de l'administrateur qui fait la demande
     * @return le compte modifié, ou vide s'il n'existe pas
     * @throws ServiceException si l'administrateur veut désactiver son propre compte
     */
    Optional<UtilisateurAdminDto> changerActif(Long id, boolean actif, String loginAdmin);
}
