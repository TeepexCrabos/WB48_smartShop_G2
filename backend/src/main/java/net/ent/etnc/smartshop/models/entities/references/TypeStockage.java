package net.ent.etnc.smartshop.models.entities.references;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Type de stockage.
 */
@Getter
@RequiredArgsConstructor
public enum TypeStockage {
    /** SSD NVMe. */
    NVME("SSD NVMe"),
    /** SSD SATA. */
    SATA("SSD SATA"),
    /** Disque dur. */
    HDD("Disque dur"),
    ;

    /** Libellé affiché au client. */
    private final String libelle;
}
