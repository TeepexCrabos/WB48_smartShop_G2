package net.ent.etnc.smartshop.dtos.admin;

import lombok.*;

/**
 * Élément d'une liste fermée (marque ou socket), pour les listes déroulantes de l'administration (RG6).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReferenceDto {

    /** Identifiant, à renvoyer dans idMarque, idSocket ou idsSockets. */
    private Long id;

    /** Nom de la marque ou libellé du socket. */
    private String libelle;
}
