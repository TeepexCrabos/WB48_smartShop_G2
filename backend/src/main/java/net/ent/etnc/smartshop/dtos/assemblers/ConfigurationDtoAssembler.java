package net.ent.etnc.smartshop.dtos.assemblers;

import lombok.RequiredArgsConstructor;
import net.ent.etnc.smartshop.dtos.ConfigDetailDto;
import net.ent.etnc.smartshop.dtos.ConfigResumeDto;
import net.ent.etnc.smartshop.dtos.PieceDto;
import net.ent.etnc.smartshop.models.entities.Configuration;
import net.ent.etnc.smartshop.models.entities.Piece;
import net.ent.etnc.smartshop.models.services.PrixService;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;

/**
 * Passe d'une Configuration à ses DTO, en y ajoutant les valeurs calculées.
 * Pas de toEntity : la boutique est en lecture seule.
 */
@Component
@RequiredArgsConstructor
public class ConfigurationDtoAssembler {

    /** Affiché quand la configuration n'a pas de carte graphique. */
    private static final String GRAPHIQUE_INTEGRE = "Graphique intégré";

    /** Prix, promotion, ventes et état incomplète. */
    private final PrixService prixService;

    /**
     * @param entity configuration lue en base
     * @return sa miniature
     */
    public ConfigResumeDto toResume(Configuration entity) {
        return remplirResume(ConfigResumeDto.builder(), entity).build();
    }

    /**
     * @param entities configurations lues en base
     * @return leurs miniatures, dans le même ordre
     */
    public List<ConfigResumeDto> toResumes(Collection<Configuration> entities) {
        return entities.stream().map(this::toResume).toList();
    }

    /**
     * @param entity configuration lue en base
     * @return sa fiche complète
     */
    public ConfigDetailDto toDetail(Configuration entity) {
        return remplirResume(ConfigDetailDto.builder(), entity)
                .description(entity.getDescription())
                .fraisMontage(entity.getFraisMontage())
                .nbVentes(prixService.nbVentes(entity))
                .pieces(entity.getPieces().stream().map(this::toPieceDto).toList())
                .build();
    }

    /**
     * Champs communs à la miniature et à la fiche : écrits une seule fois.
     *
     * @param builder builder de la miniature ou de la fiche
     * @param entity  configuration
     * @param <B>     type du builder, rendu tel quel pour continuer à le remplir
     * @return le builder rempli
     */
    private <B extends ConfigResumeDto.ConfigResumeDtoBuilder<?, ?>> B remplirResume(B builder, Configuration entity) {
        builder.id(entity.getId())
                .nom(entity.getNom())
                .image(entity.getImage())
                .usagePrincipal(entity.getUsagePrincipal())
                .nomCarteGraphique(entity.getCarteGraphique() == null ? GRAPHIQUE_INTEGRE : entity.getCarteGraphique().getNom())
                .prixTotal(prixService.prixTotal(entity))
                .prixRemise(prixService.prixRemise(entity))
                // une promotion passée ou future ne s'affiche pas
                .promoPourcentage(prixService.estEnPromo(entity) ? entity.getPromoPourcentage() : null)
                .note(entity.getNote())
                .incomplete(prixService.estIncomplete(entity));
        return builder;
    }

    /**
     * @param piece pièce lue en base
     * @return son DTO
     */
    private PieceDto toPieceDto(Piece piece) {
        return PieceDto.builder()
                .id(piece.getId())
                .type(piece.getTypePiece())
                .nom(piece.getNom())
                .marque(piece.getMarque().getNom())
                .prix(piece.getPrix())
                .caracteristiques(piece.getCaracteristiques())
                .build();
    }
}
