package net.ent.etnc.smartshop.models.services.impl;

import net.ent.etnc.smartshop.dtos.ConfigResumeDto;
import net.ent.etnc.smartshop.dtos.assemblers.ConfigurationDtoAssembler;
import net.ent.etnc.smartshop.models.entities.Configuration;
import net.ent.etnc.smartshop.models.entities.ListeSouhait;
import net.ent.etnc.smartshop.models.entities.Utilisateur;
import net.ent.etnc.smartshop.models.repository.ListeSouhaitRepository;
import net.ent.etnc.smartshop.models.services.PrixService;
import net.ent.etnc.smartshop.models.services.ServiceConfiguration;
import net.ent.etnc.smartshop.models.services.ServiceListeSouhait;
import net.ent.etnc.smartshop.models.services.ServiceUtilisateur;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * Implémentation de la gestion des listes de souhaits.
 */
@Service
public class ServiceListeSouhaitImpl implements ServiceListeSouhait {

    private final ListeSouhaitRepository listeSouhaitRepository;
    private final ServiceUtilisateur serviceUtilisateur;
    private final ServiceConfiguration serviceConfiguration;
    private final ConfigurationDtoAssembler configurationDtoAssembler;
    private final PrixService prixService;

    public ServiceListeSouhaitImpl(
        ListeSouhaitRepository listeSouhaitRepository,
        ServiceUtilisateur serviceUtilisateur,
        ServiceConfiguration serviceConfiguration,
        ConfigurationDtoAssembler configurationDtoAssembler,
        PrixService prixService) {

        this.listeSouhaitRepository = listeSouhaitRepository;
        this.serviceUtilisateur = serviceUtilisateur;
        this.serviceConfiguration = serviceConfiguration;
        this.configurationDtoAssembler = configurationDtoAssembler;
        this.prixService = prixService;
    }

    /**
     * Retrouve l'utilisateur à partir de son login.
     */
    private Utilisateur trouverUtilisateur(String login) {
        return serviceUtilisateur.findByLogin(login)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Utilisateur introuvable"
            ));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConfigResumeDto> findByUtilisateurLogin(String login) {
        Utilisateur utilisateur = trouverUtilisateur(login);

        List<Configuration> configurations = listeSouhaitRepository
            .findByUtilisateur_IdAndConfiguration_SupprimeFalseOrderByConfiguration_NomAsc(utilisateur.getId())
            .stream()
            .map(ListeSouhait::getConfiguration)
            .toList();

        return configurationDtoAssembler.toResumes(configurations);
    }

    @Override
    @Transactional
    public void ajouter(String login, Long idConfiguration) {
        Utilisateur utilisateur = trouverUtilisateur(login);

        Configuration configuration = serviceConfiguration
            .findVisibleById(idConfiguration)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Configuration introuvable"
            ));

        // Un ajout répété ne crée jamais de doublon.
        if (listeSouhaitRepository.existsByUtilisateur_IdAndConfiguration_Id(
            utilisateur.getId(), idConfiguration)) {
            return;
        }

        // Une configuration incomplète reste visible, mais ne peut pas être ajoutée.
        if (prixService.estIncomplete(configuration)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cette configuration est incomplète et ne peut pas être ajoutée aux souhaits"
            );
        }

        listeSouhaitRepository.save(new ListeSouhait(utilisateur, configuration));
    }

    @Override
    @Transactional
    public void retirer(String login, Long idConfiguration) {
        Utilisateur utilisateur = trouverUtilisateur(login);

        // Supprimer un souhait absent ne provoque pas d'erreur.
        listeSouhaitRepository.deleteByUtilisateur_IdAndConfiguration_Id(
            utilisateur.getId(), idConfiguration);
    }

    @Override
    @Transactional
    public void retirerConfigurations(
        Utilisateur utilisateur,
        Collection<Long> idsConfigurations) {

        Objects.requireNonNull(utilisateur, "L'utilisateur est obligatoire");

        if (idsConfigurations == null || idsConfigurations.isEmpty()) {
            return;
        }

        List<Long> ids = idsConfigurations.stream()
            .filter(Objects::nonNull)
            .distinct()
            .toList();

        if (ids.isEmpty()) {
            return;
        }

        listeSouhaitRepository.supprimerConfigurations(
            utilisateur.getId(), ids);
    }
}
