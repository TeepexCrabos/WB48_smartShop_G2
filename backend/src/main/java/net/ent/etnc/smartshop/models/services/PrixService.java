package net.ent.etnc.smartshop.models.services;

import lombok.RequiredArgsConstructor;
import net.ent.etnc.smartshop.models.entities.Configuration;
import net.ent.etnc.smartshop.models.entities.Piece;
import net.ent.etnc.smartshop.models.repository.ConfigurationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/**
 * Les valeurs calculées d'une configuration, jamais stockées (RG13, RG15, RG16) : elles restent justes
 * quand l'administrateur change le prix d'une pièce ou quand une commande est validée.
 */
@Service
@RequiredArgsConstructor
public class PrixService {

    /** Pour passer d'un pourcentage à un coefficient. */
    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    /** Pour compter les ventes. */
    private final ConfigurationRepository configurationRepository;

    /**
     * RG13 : prix normal, sans promotion.
     *
     * @param configuration configuration
     * @return somme des prix des pièces + frais de montage, à 2 décimales
     */
    public BigDecimal prixTotal(Configuration configuration) {
        return configuration.getPieces().stream()
                .map(Piece::getPrix)
                .reduce(configuration.getFraisMontage(), BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * @param configuration configuration
     * @return vrai si une promotion est en cours aujourd'hui, premier et dernier jour compris
     */
    public boolean estEnPromo(Configuration configuration) {
        if (configuration.getPromoPourcentage() == null) {
            return false;
        }
        LocalDate aujourdhui = LocalDate.now();
        return !aujourdhui.isBefore(configuration.getPromoDebut()) && !aujourdhui.isAfter(configuration.getPromoFin());
    }

    /**
     * @param configuration configuration
     * @return prixTotal x (1 - promoPourcentage / 100), à 2 décimales, ou null sans promotion en cours
     */
    public BigDecimal prixRemise(Configuration configuration) {
        if (!estEnPromo(configuration)) {
            return null;
        }
        BigDecimal reste = CENT.subtract(BigDecimal.valueOf(configuration.getPromoPourcentage()));
        return prixTotal(configuration).multiply(reste).divide(CENT, 2, RoundingMode.HALF_UP);
    }

    /**
     * Prix que le client paierait aujourd'hui : sert au filtre budgetMax, et plus tard au panier.
     *
     * @param configuration configuration
     * @return prix remisé si une promotion est en cours, prix total sinon
     */
    public BigDecimal prixActuel(Configuration configuration) {
        BigDecimal remise = prixRemise(configuration);
        return remise != null ? remise : prixTotal(configuration);
    }

    /**
     * RG16 : une configuration est incomplète dès qu'une de ses pièces est supprimée.
     *
     * @param configuration configuration
     * @return vrai si elle est incomplète (visible, mais pas commandable)
     */
    public boolean estIncomplete(Configuration configuration) {
        return configuration.getPieces().stream().anyMatch(Piece::isSupprime);
    }

    /**
     * RG15 : nombre de ventes (commandes validées, pas les paniers).
     *
     * @param configuration configuration
     * @return nombre de ventes
     */
    @Transactional(readOnly = true)
    public long nbVentes(Configuration configuration) {
        return configurationRepository.compterVentes(configuration.getId());
    }
}
