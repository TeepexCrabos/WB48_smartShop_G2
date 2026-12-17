package net.ent.etnc.smartshop.models.services.impl;

import lombok.RequiredArgsConstructor;
import net.ent.etnc.smartshop.dtos.CommandeDto;
import net.ent.etnc.smartshop.dtos.ConfigResumeDto;
import net.ent.etnc.smartshop.dtos.PanierDto;
import net.ent.etnc.smartshop.dtos.assemblers.CommandeDtoAssembler;
import net.ent.etnc.smartshop.dtos.assemblers.ConfigurationDtoAssembler;
import net.ent.etnc.smartshop.models.entities.Commande;
import net.ent.etnc.smartshop.models.entities.Configuration;
import net.ent.etnc.smartshop.models.entities.LigneCommande;
import net.ent.etnc.smartshop.models.entities.Utilisateur;
import net.ent.etnc.smartshop.models.entities.references.StatutCommande;
import net.ent.etnc.smartshop.models.repository.CommandeRepository;
import net.ent.etnc.smartshop.models.services.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Implémentation de {@link ServicePanier}.
 */
@Service
@RequiredArgsConstructor
public class ServicePanierImpl implements ServicePanier {

    private final CommandeRepository commandeRepository;
    private final ServiceUtilisateur serviceUtilisateur;
    private final ServiceConfiguration serviceConfiguration;
    private final ServiceListeSouhait serviceListeSouhait;
    private final PrixService prixService;
    private final ConfigurationDtoAssembler configurationDtoAssembler;
    private final CommandeDtoAssembler commandeDtoAssembler;

    @Override
    @Transactional(readOnly = true)
    public PanierDto lire(String login) {
        return commandeRepository.findByUtilisateur_IdAndStatut(trouverUtilisateur(login).getId(), StatutCommande.PANIER)
                .map(this::toDto)
                .orElseGet(ServicePanierImpl::panierVide);
    }

    @Override
    @Transactional
    public PanierDto ajouter(String login, Long idConfiguration) {
        Utilisateur utilisateur = trouverUtilisateur(login);
        Commande panier = commandeRepository.verrouillerPanier(utilisateur.getId()).orElse(null);

        // Déjà dans le panier : on répond 200, même si elle est devenue incomplète depuis (RG16 : elle y reste)
        if (panier != null && contient(panier, idConfiguration)) {
            return toDto(panier);
        }
        Configuration configuration = serviceConfiguration.findVisibleById(idConfiguration)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Configuration introuvable"));
        refuserSiIndisponible(configuration);

        if (panier == null) {
            commandeRepository.creerPanierSiAbsent(utilisateur.getId());
            // Absent malgré tout : validé entre-temps par une autre demande du même client
            panier = commandeRepository.verrouillerPanier(utilisateur.getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                            "Votre panier vient d'être validé : recommencez l'ajout"));
        }
        // Pas de save ici : la ligne est enregistrée à la fin de la transaction (cascade sur Commande.lignes)
        panier.ajouterConfiguration(configuration);
        return toDto(panier);
    }

    @Override
    @Transactional
    public PanierDto retirer(String login, Long idConfiguration) {
        return commandeRepository.verrouillerPanier(trouverUtilisateur(login).getId())
                .map(panier -> {
                    panier.retirerConfiguration(idConfiguration);
                    return toDto(panier);
                })
                .orElseGet(ServicePanierImpl::panierVide);
    }

    /** Une seule transaction : si une étape échoue, rien n'est enregistré et le panier reste un panier. */
    @Override
    @Transactional
    public CommandeDto valider(String login) {
        Utilisateur utilisateur = trouverUtilisateur(login);
        Commande commande = commandeRepository.verrouillerPanier(utilisateur.getId())
                .filter(panier -> !panier.getLignes().isEmpty())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Votre panier est vide"));

        // Toutes les configurations sont vérifiées avant de figer le premier prix (RG21)
        commande.getLignes().forEach(ligne -> refuserSiIndisponible(ligne.getConfiguration()));
        commande.getLignes().forEach(ligne -> ligne.setPrixUnitairePaye(prixService.prixActuel(ligne.getConfiguration())));
        commande.setStatut(StatutCommande.VALIDEE);
        commande.setDateValidation(LocalDate.now());

        CommandeDto dto = commandeDtoAssembler.toDto(commande);
        // En dernier : cette méthode enregistre la commande puis vide la mémoire d'Hibernate (clearAutomatically)
        serviceListeSouhait.retirerConfigurations(utilisateur,
                dto.getLignes().stream().map(CommandeDto.Ligne::getIdConfiguration).toList());
        return dto;
    }

    // ---------------------------------------------------------------------------------------------

    private Utilisateur trouverUtilisateur(String login) {
        return serviceUtilisateur.findByLogin(login)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable"));
    }

    private static boolean contient(Commande panier, Long idConfiguration) {
        return panier.getLignes().stream().anyMatch(l -> l.getConfiguration().getId().equals(idConfiguration));
    }

    /** RG16 et RG21 : on ne commande ni une configuration incomplète, ni une configuration retirée du catalogue. */
    private void refuserSiIndisponible(Configuration configuration) {
        if (configuration.isSupprime()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La configuration " + configuration.getNom() + " n'est plus en vente : retirez-la du panier");
        }
        if (prixService.estIncomplete(configuration)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La configuration " + configuration.getNom() + " est incomplète : une de ses pièces n'est plus disponible");
        }
    }

    private static PanierDto panierVide() {
        return new PanierDto(List.of(), BigDecimal.ZERO);
    }

    private PanierDto toDto(Commande panier) {
        // Toujours dans le même ordre, pour que les lignes ne changent pas de place à l'écran
        List<Configuration> configurations = panier.getLignes().stream()
                .map(LigneCommande::getConfiguration)
                .sorted(Comparator.comparing(Configuration::getId))
                .toList();
        BigDecimal total = configurations.stream()
                .map(prixService::prixActuel)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new PanierDto(configurations.stream().map(this::toLigne).toList(), total);
    }

    /** Une configuration retirée du catalogue est aussi marquée incomplète : le front la signale de la même façon. */
    private ConfigResumeDto toLigne(Configuration configuration) {
        ConfigResumeDto ligne = configurationDtoAssembler.toResume(configuration);
        ligne.setIncomplete(ligne.isIncomplete() || configuration.isSupprime());
        return ligne;
    }
}
