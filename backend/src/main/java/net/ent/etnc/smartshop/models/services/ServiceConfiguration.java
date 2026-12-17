package net.ent.etnc.smartshop.models.services;

import net.ent.etnc.smartshop.models.entities.Configuration;
import net.ent.etnc.smartshop.models.entities.references.UsagePrincipal;
import net.ent.etnc.smartshop.models.services.commons.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Service des configurations : CRUD commun + lectures de la boutique (jamais de configuration supprimée).
 */
public interface ServiceConfiguration extends Service<Configuration, Long> {

    /**
     * Boutique : les configurations incomplètes y restent visibles.
     *
     * @param usage     usage voulu (null = tous)
     * @param budgetMax prix maximum, comparé au prix remisé s'il y a une promotion (null = pas de limite)
     * @param pageable  page demandée (son tri est ignoré)
     * @return une page de configurations, par ordre de création
     */
    Page<Configuration> rechercher(UsagePrincipal usage, BigDecimal budgetMax, Pageable pageable);

    /**
     * @param id id cherché
     * @return la configuration, ou vide si elle n'existe pas ou si elle est supprimée
     */
    Optional<Configuration> findVisibleById(Long id);

    /**
     * Accueil, sans les configurations incomplètes.
     *
     * @param limite nombre maximum de configurations
     * @return celles qui ont une promotion en cours aujourd'hui
     */
    List<Configuration> findPromotions(int limite);

    /**
     * Accueil, sans les configurations incomplètes.
     *
     * @param limite nombre maximum de configurations
     * @return les plus vendues d'abord
     */
    List<Configuration> findMeilleuresVentes(int limite);

    /**
     * Accueil, sans les configurations incomplètes.
     *
     * @param limite nombre maximum de configurations
     * @return les mieux notées d'abord, celles sans note à la fin
     */
    List<Configuration> findMieuxNotees(int limite);
}
