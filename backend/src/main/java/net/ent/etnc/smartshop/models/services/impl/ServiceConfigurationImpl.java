package net.ent.etnc.smartshop.models.services.impl;

import net.ent.etnc.smartshop.models.entities.Configuration;
import net.ent.etnc.smartshop.models.entities.references.UsagePrincipal;
import net.ent.etnc.smartshop.models.repository.ConfigurationRepository;
import net.ent.etnc.smartshop.models.services.PrixService;
import net.ent.etnc.smartshop.models.services.ServiceConfiguration;
import net.ent.etnc.smartshop.models.services.commons.AbstractService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Implémentation de {@link ServiceConfiguration}.
 * Le prix n'existe pas en base : les filtres et les tris se font en Java, après le calcul.
 * C'est suffisant pour un catalogue d'une dizaine de configurations.
 */
@Service
public class ServiceConfigurationImpl extends AbstractService<Configuration, ConfigurationRepository> implements ServiceConfiguration {

    /** Calcul des prix et de l'état incomplète. */
    private final PrixService prixService;

    /**
     * @param repository  accès aux configurations
     * @param prixService calculs
     */
    public ServiceConfigurationImpl(ConfigurationRepository repository, PrixService prixService) {
        super(repository);
        this.prixService = prixService;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Configuration> rechercher(UsagePrincipal usage, BigDecimal budgetMax, Pageable pageable) {
        List<Configuration> trouvees = repository.findBySupprimeFalseOrderById().stream()
                .filter(c -> usage == null || c.getUsagePrincipal() == usage)
                .filter(c -> budgetMax == null || prixService.prixActuel(c).compareTo(budgetMax) <= 0)
                .toList();
        List<Configuration> page = trouvees.stream()
                .skip(pageable.getOffset())
                .limit(pageable.getPageSize())
                .toList();
        return new PageImpl<>(page, pageable, trouvees.size());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Configuration> findVisibleById(Long id) {
        return repository.findByIdAndSupprimeFalse(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Configuration> findPromotions(int limite) {
        return completes().filter(prixService::estEnPromo).limit(limite).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Configuration> findMeilleuresVentes(int limite) {
        Map<Long, Long> ventes = repository.compterVentesParConfiguration().stream()
                .collect(Collectors.toMap(ConfigurationRepository.Ventes::getIdConfiguration,
                        ConfigurationRepository.Ventes::getNbVentes));
        // tri stable : à égalité, l'ordre de création est gardé
        return completes()
                .sorted(Comparator.comparing((Configuration c) -> ventes.getOrDefault(c.getId(), 0L)).reversed())
                .limit(limite)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Configuration> findMieuxNotees(int limite) {
        return completes()
                .sorted(Comparator.comparing(Configuration::getNote, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(limite)
                .toList();
    }

    /**
     * @return les configurations que l'accueil peut mettre en avant : ni supprimées, ni incomplètes
     */
    private Stream<Configuration> completes() {
        return repository.findBySupprimeFalseOrderById().stream().filter(c -> !prixService.estIncomplete(c));
    }

    /**
     * Suppression logique par la colonne supprime (RG10), et non par date_archive comme dans le socle :
     * les commandes passées doivent continuer à l'afficher (voir CHOIX.md).
     *
     * @param id id à supprimer
     */
    @Override
    @Transactional
    public void deleteById(Long id) {
        // pas de save : dans une transaction, Hibernate enregistre seul la modification
        repository.findById(id).ifPresent(e -> e.setSupprime(true));
    }

    @Override
    @Transactional
    public void delete(Configuration entity) {
        deleteById(entity.getId());
    }

    @Override
    @Transactional
    public Optional<Configuration> restoreSoftDelete(Long id) {
        Optional<Configuration> entity = repository.findById(id);
        entity.ifPresent(e -> e.setSupprime(false));
        return entity;
    }
}
