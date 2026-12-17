package net.ent.etnc.smartshop.models.controller;

import jakarta.validation.constraints.Min;
import net.ent.etnc.smartshop.dtos.ConfigDetailDto;
import net.ent.etnc.smartshop.dtos.ConfigResumeDto;
import net.ent.etnc.smartshop.models.entities.references.UsagePrincipal;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.List;

/**
 * API de la boutique : /api/configs, en lecture seule et publique (SecurityConfig).
 * Ne pas mettre RoleRequis ici : cela redemanderait un jeton.
 */
@RequestMapping("/api/configs")
public interface ControllerConfiguration {

    /**
     * GET /api/configs?usage=JEU&amp;budgetMax=1500&amp;page=0&amp;size=6
     *
     * @param usage     usage voulu, facultatif
     * @param budgetMax prix maximum, remise comprise, facultatif
     * @param pageable  page (à partir de 0) et size (6 par défaut)
     * @return 200 et {content: [miniatures], page: {size, number, totalElements, totalPages}}
     */
    @GetMapping({"", "/"})
    ResponseEntity<PagedModel<ConfigResumeDto>> rechercher(@RequestParam(required = false) UsagePrincipal usage,
                                                           @RequestParam(required = false) BigDecimal budgetMax,
                                                           @PageableDefault(size = 6) Pageable pageable);

    /**
     * GET /api/configs/promotions : bloc de la page d'accueil, sans les configurations incomplètes.
     *
     * @param limite nombre maximum de miniatures, 6 par défaut, 1 au minimum
     * @return 200 et les configurations en promotion aujourd'hui
     */
    @GetMapping({"/promotions", "/promotions/"})
    ResponseEntity<List<ConfigResumeDto>> findPromotions(@RequestParam(defaultValue = "6") @Min(1) int limite);

    /**
     * GET /api/configs/meilleures-ventes : bloc de la page d'accueil, sans les configurations incomplètes.
     *
     * @param limite nombre maximum de miniatures, 6 par défaut, 1 au minimum
     * @return 200 et les configurations les plus vendues d'abord
     */
    @GetMapping({"/meilleures-ventes", "/meilleures-ventes/"})
    ResponseEntity<List<ConfigResumeDto>> findMeilleuresVentes(@RequestParam(defaultValue = "6") @Min(1) int limite);

    /**
     * GET /api/configs/mieux-notees : bloc de la page d'accueil, sans les configurations incomplètes.
     *
     * @param limite nombre maximum de miniatures, 6 par défaut, 1 au minimum
     * @return 200 et les configurations les mieux notées d'abord
     */
    @GetMapping({"/mieux-notees", "/mieux-notees/"})
    ResponseEntity<List<ConfigResumeDto>> findMieuxNotees(@RequestParam(defaultValue = "6") @Min(1) int limite);

    /**
     * GET /api/configs/{id}
     *
     * @param id id cherché
     * @return 200 et la fiche complète, ou 404 si la configuration n'existe pas ou est supprimée
     */
    @GetMapping({"/{id}", "/{id}/"})
    ResponseEntity<ConfigDetailDto> findById(@PathVariable("id") Long id);
}
