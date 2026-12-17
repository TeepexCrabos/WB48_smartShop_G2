package net.ent.etnc.smartshop.models.services.impl;

import net.ent.etnc.smartshop.dtos.CommandeDto;
import net.ent.etnc.smartshop.models.entities.Commande;
import net.ent.etnc.smartshop.models.entities.Configuration;
import net.ent.etnc.smartshop.models.entities.LigneCommande;
import net.ent.etnc.smartshop.models.entities.Utilisateur;
import net.ent.etnc.smartshop.models.entities.references.Role;
import net.ent.etnc.smartshop.models.entities.references.StatutCommande;
import net.ent.etnc.smartshop.models.repository.CommandeRepository;
import net.ent.etnc.smartshop.models.services.ServiceUtilisateur;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServiceCommandeImplTest {

    @Mock private CommandeRepository commandeRepository;
    @Mock private ServiceUtilisateur serviceUtilisateur;

    private ServiceCommandeImpl service;
    private Utilisateur utilisateur;

    @BeforeEach
    void setUp() {
        service = new ServiceCommandeImpl(commandeRepository, serviceUtilisateur);
        utilisateur = new Utilisateur("Test", "Client", "client@test.fr", "secret", Role.CLIENT);
        utilisateur.setId(10L);
        lenient().when(serviceUtilisateur.findByLogin("client@test.fr")).thenReturn(Optional.of(utilisateur));
    }

    @Test
    void historiqueRetourneLesCommandesValideesDuClientAvecLeTotalPaye() {
        Commande commande = new Commande(utilisateur);
        commande.setId(100L);
        commande.setStatut(StatutCommande.VALIDEE);
        commande.setDateValidation(LocalDate.of(2026, 12, 10));

        Configuration configuration = new Configuration();
        configuration.setId(42L);
        configuration.setNom("PC Gamer");
        commande.ajouterConfiguration(configuration);
        LigneCommande ligne = commande.getLignes().getFirst();
        ligne.setPrixUnitairePaye(new BigDecimal("1299.90"));

        when(commandeRepository.findByUtilisateur_IdAndStatutOrderByDateValidationDescIdDesc(
            10L, StatutCommande.VALIDEE)).thenReturn(List.of(commande));

        List<CommandeDto> resultat = service.historique("client@test.fr");

        assertEquals(1, resultat.size());
        CommandeDto dto = resultat.getFirst();
        assertEquals(100L, dto.getId());
        assertEquals(LocalDate.of(2026, 12, 10), dto.getDateValidation());
        assertEquals(1, dto.getLignes().size());
        assertEquals(42L, dto.getLignes().getFirst().getIdConfiguration());
        assertEquals("PC Gamer", dto.getLignes().getFirst().getNomConfiguration());
        assertEquals(new BigDecimal("1299.90"), dto.getLignes().getFirst().getPrixUnitairePaye());
        assertEquals(new BigDecimal("1299.90"), dto.getTotal());

        verify(commandeRepository).findByUtilisateur_IdAndStatutOrderByDateValidationDescIdDesc(
            10L, StatutCommande.VALIDEE);
    }

    @Test
    void historiqueVideRetourneUneListeVide() {
        when(commandeRepository.findByUtilisateur_IdAndStatutOrderByDateValidationDescIdDesc(
            10L, StatutCommande.VALIDEE)).thenReturn(List.of());

        assertTrue(service.historique("client@test.fr").isEmpty());
    }

    @Test
    void historiqueNeChercheQueLesCommandesValidees() {
        when(commandeRepository.findByUtilisateur_IdAndStatutOrderByDateValidationDescIdDesc(
            10L, StatutCommande.VALIDEE)).thenReturn(List.of());

        service.historique("client@test.fr");

        ArgumentCaptor<StatutCommande> statut = ArgumentCaptor.forClass(StatutCommande.class);
        verify(commandeRepository).findByUtilisateur_IdAndStatutOrderByDateValidationDescIdDesc(
            eq(10L), statut.capture());
        assertEquals(StatutCommande.VALIDEE, statut.getValue());
        verify(commandeRepository, never()).findByStatutOrderByDateValidationDescIdDesc(StatutCommande.PANIER);
    }

    @Test
    void utilisateurInconnuRetourne404() {
        when(serviceUtilisateur.findByLogin("absent@test.fr")).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
            () -> service.historique("absent@test.fr"));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verifyNoInteractions(commandeRepository);
    }
}
