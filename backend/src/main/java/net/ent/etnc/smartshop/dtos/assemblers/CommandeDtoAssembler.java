package net.ent.etnc.smartshop.dtos.assemblers;

import net.ent.etnc.smartshop.dtos.CommandeDto;
import net.ent.etnc.smartshop.models.entities.Commande;
import net.ent.etnc.smartshop.models.entities.LigneCommande;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Comparator;

/**
 * Passe d'une commande validée à son DTO, le même que celui de l'historique.
 */
@Component
public class CommandeDtoAssembler {

    /**
     * @param commande commande validée : tous ses prix sont figés
     * @return son DTO, avec les prix payés
     */
    public CommandeDto toDto(Commande commande) {
        return CommandeDto.builder()
                .id(commande.getId())
                .dateValidation(commande.getDateValidation())
                .lignes(commande.getLignes().stream()
                        .sorted(Comparator.comparing((LigneCommande l) -> l.getConfiguration().getId()))
                        .map(l -> new CommandeDto.Ligne(l.getConfiguration().getId(), l.getConfiguration().getNom(),
                                l.getPrixUnitairePaye()))
                        .toList())
                .total(commande.getLignes().stream()
                        .map(LigneCommande::getPrixUnitairePaye)
                        .reduce(BigDecimal.ZERO, BigDecimal::add))
                .build();
    }
}
