
package net.ent.etnc.smartshop.models.services.impl;

import lombok.RequiredArgsConstructor;
import net.ent.etnc.smartshop.dtos.CommandeDto;
import net.ent.etnc.smartshop.models.entities.Commande;
import net.ent.etnc.smartshop.models.entities.Utilisateur;
import net.ent.etnc.smartshop.models.entities.references.StatutCommande;
import net.ent.etnc.smartshop.models.repository.CommandeRepository;
import net.ent.etnc.smartshop.models.services.ServiceCommande;
import net.ent.etnc.smartshop.models.services.ServiceUtilisateur;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * Consultation de l'historique personnel des commandes.
 */
@Service
@RequiredArgsConstructor
public class ServiceCommandeImpl implements ServiceCommande {

    private final CommandeRepository commandeRepository;
    private final ServiceUtilisateur serviceUtilisateur;

    @Override
    @Transactional(readOnly = true)
    public List<CommandeDto> historique(String login) {

        // Le login provient du JWT, jamais d'un paramètre envoyé par le front.
        Utilisateur utilisateur = serviceUtilisateur.findByLogin(login)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Utilisateur introuvable"
            ));

        // On ne récupère que les commandes validées de cet utilisateur.
        List<Commande> commandes = commandeRepository
            .findByUtilisateur_IdAndStatutOrderByDateValidationDescIdDesc(
                utilisateur.getId(),
                StatutCommande.VALIDEE
            );

        return commandes.stream()
            .map(this::convertir)
            .toList();
    }

    /**
     * Convertit une commande en DTO client.
     */
    private CommandeDto convertir(Commande commande) {

        List<CommandeDto.Ligne> lignes = commande.getLignes().stream()
            .map(ligne -> CommandeDto.Ligne.builder()
                .idConfiguration(ligne.getConfiguration().getId())
                .nomConfiguration(ligne.getConfiguration().getNom())
                .prixUnitairePaye(ligne.getPrixUnitairePaye())
                .build())
            .toList();

        BigDecimal total = lignes.stream()
            .map(CommandeDto.Ligne::getPrixUnitairePaye)
            .filter(Objects::nonNull)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        return CommandeDto.builder()
            .id(commande.getId())
            .dateValidation(commande.getDateValidation())
            .lignes(lignes)
            .total(total)
            .build();
    }
}
