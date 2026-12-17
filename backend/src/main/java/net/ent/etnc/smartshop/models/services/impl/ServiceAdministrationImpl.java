package net.ent.etnc.smartshop.models.services.impl;

import lombok.RequiredArgsConstructor;
import net.ent.etnc.smartshop.dtos.admin.*;
import net.ent.etnc.smartshop.dtos.assemblers.AdminDtoAssembler;
import net.ent.etnc.smartshop.models.entities.*;
import net.ent.etnc.smartshop.models.entities.references.StatutCommande;
import net.ent.etnc.smartshop.models.repository.*;
import net.ent.etnc.smartshop.models.services.ServiceAdministration;
import net.ent.etnc.smartshop.models.services.ServiceCompatibilite;
import net.ent.etnc.smartshop.models.services.ServiceConfiguration;
import net.ent.etnc.smartshop.models.services.ServicePiece;
import net.ent.etnc.smartshop.models.services.exception.ServiceException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Implémentation de {@link ServiceAdministration}.
 * <p>
 * Les méthodes sont transactionnelles : une entité lue puis modifiée dans la même méthode est enregistrée
 * seule par Hibernate à la fin de la transaction (pas besoin d'appeler save).
 */
@Service
@RequiredArgsConstructor
public class ServiceAdministrationImpl implements ServiceAdministration {

    private final MarqueRepository marqueRepository;
    private final SocketRepository socketRepository;
    private final PieceRepository pieceRepository;
    private final ConfigurationRepository configurationRepository;
    private final CommandeRepository commandeRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final ServicePiece servicePiece;
    private final ServiceConfiguration serviceConfiguration;
    private final ServiceCompatibilite serviceCompatibilite;
    private final AdminDtoAssembler assembler;

    // ---------------------------------------------------------------------------------------------
    // Référentiels
    // ---------------------------------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public List<ReferenceDto> marques() {
        return marqueRepository.findAll(Sort.by("nom")).stream().map(assembler::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReferenceDto> sockets() {
        return socketRepository.findAll(Sort.by("libelle")).stream().map(assembler::toDto).toList();
    }

    // ---------------------------------------------------------------------------------------------
    // Pièces
    // ---------------------------------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public List<PieceAdminDto> pieces() {
        return pieceRepository.findAll(Sort.by("id")).stream().map(assembler::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PieceAdminDto> piece(Long id) {
        return pieceRepository.findById(id).map(assembler::toDto);
    }

    @Override
    @Transactional
    public PieceAdminDto creerPiece(PieceAdminDto dto) {
        Piece piece = assembler.nouvellePiece(dto.getType());
        assembler.remplir(dto, piece);
        return assembler.toDto(servicePiece.create(piece));
    }

    @Override
    @Transactional
    public Optional<PieceAdminDto> modifierPiece(Long id, PieceAdminDto dto) {
        Optional<Piece> trouvee = pieceRepository.findById(id);
        if (trouvee.isEmpty()) {
            // Id inconnu : ce n'est pas une règle métier, le contrôleur répondra 404
            return Optional.empty();
        }
        Piece piece = trouvee.get();
        // Héritage JOINED : changer le type voudrait dire changer de table. On supprime et on recrée à la place.
        if (piece.getTypePiece() != dto.getType()) {
            throw new ServiceException("Le type d'une pièce ne peut pas changer : supprimez-la et créez-en une nouvelle");
        }
        assembler.remplir(dto, piece);
        // Les configurations qui l'utilisent suivent le nouveau prix (RG13) : il est calculé, jamais copié
        return Optional.of(assembler.toDto(piece));
    }

    @Override
    @Transactional
    public Optional<SuppressionPieceDto> supprimerPiece(Long id) {
        Optional<Piece> piece = pieceRepository.findById(id);
        if (piece.isEmpty()) {
            return Optional.empty();
        }
        if (piece.get().isSupprime()) {
            // Déjà supprimée : aucune configuration ne devient incomplète cette fois-ci
            return Optional.of(new SuppressionPieceDto(id, 0));
        }
        // On compte AVANT de supprimer : les configurations encore complètes qui utilisent la pièce
        // sont exactement celles qui vont devenir incomplètes
        long nbDevenuesIncompletes = configurationRepository.compterConfigurationsCompletesUtilisant(id);
        // Suppression logique : colonne supprime (voir CHOIX.md), toujours par le service
        servicePiece.deleteById(id);
        return Optional.of(new SuppressionPieceDto(id, nbDevenuesIncompletes));
    }

    @Override
    @Transactional
    public Optional<PieceAdminDto> restaurerPiece(Long id) {
        return servicePiece.restoreSoftDelete(id).map(assembler::toDto);
    }

    // ---------------------------------------------------------------------------------------------
    // Configurations
    // ---------------------------------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public List<ConfigAdminDto> configurations() {
        return configurationRepository.findAll(Sort.by("id")).stream().map(assembler::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ConfigAdminDto> configuration(Long id) {
        return configurationRepository.findById(id).map(assembler::toDto);
    }

    @Override
    @Transactional
    public ConfigAdminDto creerConfiguration(ConfigAdminDto dto) {
        Configuration configuration = new Configuration();
        remplirEtVerifier(dto, configuration);
        return assembler.toDto(serviceConfiguration.create(configuration));
    }

    @Override
    @Transactional
    public Optional<ConfigAdminDto> modifierConfiguration(Long id, ConfigAdminDto dto) {
        // Id inconnu : vide, le contrôleur répondra 404
        return configurationRepository.findById(id).map(configuration -> {
            remplirEtVerifier(dto, configuration);
            return assembler.toDto(configuration);
        });
    }

    /**
     * Recopie le DTO, va chercher les 8 pièces et applique les règles avant tout enregistrement.
     */
    private void remplirEtVerifier(ConfigAdminDto dto, Configuration c) {
        assembler.remplir(dto, c);
        if (!c.isPromoCoherente()) {
            throw new ServiceException("Promotion : remplissez le pourcentage et les deux dates, "
                    + "avec une date de début avant la date de fin (ou laissez les trois vides)");
        }
        c.setProcesseur(piece(dto.getIdProcesseur(), Processeur.class, "un processeur"));
        c.setCarteMere(piece(dto.getIdCarteMere(), CarteMere.class, "une carte mère"));
        c.setMemoire(piece(dto.getIdMemoire(), Memoire.class, "une mémoire"));
        c.setCarteGraphique(dto.getIdCarteGraphique() == null ? null
                : piece(dto.getIdCarteGraphique(), CarteGraphique.class, "une carte graphique"));
        c.setAlimentation(piece(dto.getIdAlimentation(), Alimentation.class, "une alimentation"));
        c.setBoitier(piece(dto.getIdBoitier(), Boitier.class, "un boîtier"));
        c.setRefroidissement(piece(dto.getIdRefroidissement(), Refroidissement.class, "un refroidissement"));
        c.setStockage(piece(dto.getIdStockage(), Stockage.class, "un stockage"));

        // Règles de compatibilité R1 à R8 (service de MICUCCI) : si une règle n'est pas respectée,
        // on refuse avec une réponse 400 qui liste toutes les erreurs. Le front (KAMAL) affiche ce message en rouge.
        // Comme la méthode est @Transactional, l'exception annule aussi les changements déjà recopiés
        // dans une configuration existante (modification) : rien n'est enregistré.
        List<String> erreurs = serviceCompatibilite.verifier(c);
        if (!erreurs.isEmpty()) {
            throw new ServiceException("Configuration incompatible : " + String.join(" ", erreurs));
        }
    }

    /**
     * @param id      id saisi dans le formulaire
     * @param type    classe attendue (Processeur, CarteMere...)
     * @param libelle nom du type pour le message, avec son article (« un processeur »)
     * @return la pièce, si elle existe, a le bon type et n'est pas supprimée
     * @throws ServiceException sinon : on ne crée pas une configuration déjà incomplète (RG16)
     */
    private <P extends Piece> P piece(Long id, Class<P> type, String libelle) {
        Piece piece = pieceRepository.findById(id)
                .orElseThrow(() -> new ServiceException("Aucune pièce ne porte l'identifiant " + id));
        if (!type.isInstance(piece)) {
            throw new ServiceException("La pièce « " + piece.getNom() + " » n'est pas " + libelle);
        }
        if (piece.isSupprime()) {
            throw new ServiceException("La pièce « " + piece.getNom() + " » est supprimée : choisissez-en une autre");
        }
        return type.cast(piece);
    }

    @Override
    @Transactional
    public boolean supprimerConfiguration(Long id) {
        if (!configurationRepository.existsById(id)) {
            return false;
        }
        serviceConfiguration.deleteById(id);
        return true;
    }

    @Override
    @Transactional
    public Optional<ConfigAdminDto> restaurerConfiguration(Long id) {
        return serviceConfiguration.restoreSoftDelete(id).map(assembler::toDto);
    }

    // ---------------------------------------------------------------------------------------------
    // Commandes et utilisateurs
    // ---------------------------------------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public List<CommandeAdminDto> commandesValidees() {
        return commandeRepository.findByStatutOrderByDateValidationDescIdDesc(StatutCommande.VALIDEE).stream()
                .map(assembler::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UtilisateurAdminDto> utilisateurs() {
        return utilisateurRepository.findAll(Sort.by("id")).stream().map(assembler::toDto).toList();
    }

    @Override
    @Transactional
    public Optional<UtilisateurAdminDto> changerActif(Long id, boolean actif, String loginAdmin) {
        return utilisateurRepository.findById(id).map(utilisateur -> {
            // Sinon le dernier administrateur pourrait se bloquer lui-même, et plus personne ne le réactiverait
            if (!actif && utilisateur.getLogin().equals(loginAdmin)) {
                throw new ServiceException("Vous ne pouvez pas désactiver votre propre compte");
            }
            utilisateur.setActif(actif);
            return assembler.toDto(utilisateur);
        });
    }
}
