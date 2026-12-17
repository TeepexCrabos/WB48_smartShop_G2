package net.ent.etnc.smartshop.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * Panier du client connecté. Les prix sont ceux d'aujourd'hui : ils sont figés seulement à la validation (RG20, RG22).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PanierDto {

    /** Configurations du panier, au même format que les miniatures de la boutique. */
    private List<ConfigResumeDto> lignes;

    /** Somme des prix actuels, promotions comprises ; 0 pour un panier vide. */
    private BigDecimal total;
}
