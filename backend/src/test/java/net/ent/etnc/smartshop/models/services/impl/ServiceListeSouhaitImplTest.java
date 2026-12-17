package net.ent.etnc.smartshop.models.services.impl;

import net.ent.etnc.smartshop.dtos.ConfigResumeDto;
import net.ent.etnc.smartshop.dtos.assemblers.ConfigurationDtoAssembler;
import net.ent.etnc.smartshop.models.entities.Configuration;
import net.ent.etnc.smartshop.models.entities.ListeSouhait;
import net.ent.etnc.smartshop.models.entities.Utilisateur;
import net.ent.etnc.smartshop.models.entities.references.Role;
import net.ent.etnc.smartshop.models.repository.ListeSouhaitRepository;
import net.ent.etnc.smartshop.models.services.PrixService;
import net.ent.etnc.smartshop.models.services.ServiceConfiguration;
import net.ent.etnc.smartshop.models.services.ServiceUtilisateur;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServiceListeSouhaitImplTest {

    @Mock private ListeSouhaitRepository repository;
    @Mock private ServiceUtilisateur serviceUtilisateur;
    @Mock private ServiceConfiguration serviceConfiguration;
    @Mock private ConfigurationDtoAssembler assembler;
    @Mock private PrixService prixService;

    private ServiceListeSouhaitImpl service;
    private Utilisateur utilisateur;
    private Configuration configuration;

    @BeforeEach
    void setUp() {
        service = new ServiceListeSouhaitImpl(
            repository, serviceUtilisateur, serviceConfiguration, assembler, prixService);
        utilisateur = new Utilisateur("Test", "Client", "client@test.fr", "secret", Role.CLIENT);
        utilisateur.setId(10L);
        configuration = new Configuration();
        configuration.setId(42L);
        configuration.setNom("PC de test");
        lenient().when(serviceUtilisateur.findByLogin("client@test.fr")).thenReturn(Optional.of(utilisateur));
    }

    @Test
    void lectureRetourneLesConfigurationsResumeesDuClientConnecte() {
        ListeSouhait souhait = new ListeSouhait(utilisateur, configuration);
        ConfigResumeDto resume = mock(ConfigResumeDto.class);
        when(repository.findByUtilisateur_IdAndConfiguration_SupprimeFalseOrderByConfiguration_NomAsc(10L)).thenReturn(List.of(souhait));
        when(assembler.toResumes(List.of(configuration))).thenReturn(List.of(resume));

        List<ConfigResumeDto> resultat = service.findByUtilisateurLogin("client@test.fr");

        assertEquals(List.of(resume), resultat);
        verify(repository).findByUtilisateur_IdAndConfiguration_SupprimeFalseOrderByConfiguration_NomAsc(10L);
        verify(assembler).toResumes(List.of(configuration));
    }

    @Test
    void ajoutEnregistreUnSouhaitValide() {
        when(serviceConfiguration.findVisibleById(42L)).thenReturn(Optional.of(configuration));
        when(repository.existsByUtilisateur_IdAndConfiguration_Id(10L, 42L)).thenReturn(false);
        when(prixService.estIncomplete(configuration)).thenReturn(false);

        service.ajouter("client@test.fr", 42L);

        ArgumentCaptor<ListeSouhait> captor = ArgumentCaptor.forClass(ListeSouhait.class);
        verify(repository).save(captor.capture());
        assertSame(utilisateur, captor.getValue().getUtilisateur());
        assertSame(configuration, captor.getValue().getConfiguration());
    }

    @Test
    void ajoutRepeteEstIdempotentEtNeCreePasDeDoublon() {
        when(serviceConfiguration.findVisibleById(42L)).thenReturn(Optional.of(configuration));
        when(repository.existsByUtilisateur_IdAndConfiguration_Id(10L, 42L)).thenReturn(true);

        assertDoesNotThrow(() -> service.ajouter("client@test.fr", 42L));

        verify(repository, never()).save(any());
        verify(prixService, never()).estIncomplete(any());
    }

    @Test
    void ajoutRefuseUneConfigurationIncompleteAvec409() {
        when(serviceConfiguration.findVisibleById(42L)).thenReturn(Optional.of(configuration));
        when(repository.existsByUtilisateur_IdAndConfiguration_Id(10L, 42L)).thenReturn(false);
        when(prixService.estIncomplete(configuration)).thenReturn(true);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
            () -> service.ajouter("client@test.fr", 42L));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(repository, never()).save(any());
    }

    @Test
    void ajoutEchoueAvec404SiLaConfigurationEstIntrouvable() {
        when(serviceConfiguration.findVisibleById(999L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
            () -> service.ajouter("client@test.fr", 999L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(repository, never()).save(any());
    }

    @Test
    void suppressionEstLimiteeAuClientConnecte() {
        service.retirer("client@test.fr", 42L);

        verify(repository).deleteByUtilisateur_IdAndConfiguration_Id(10L, 42L);
    }

    @Test
    void suppressionEnLotNettoieLesIdsNulsEtLesDoublons() {
        service.retirerConfigurations(utilisateur, java.util.Arrays.asList(42L, null, 43L, 42L));

        verify(repository).supprimerConfigurations(10L, List.of(42L, 43L));
    }

    @Test
    void suppressionEnLotVideNeLancePasDeRequete() {
        service.retirerConfigurations(utilisateur, List.of());
        verifyNoInteractions(repository);
    }

    @Test
    void utilisateurInconnuRetourne404() {
        when(serviceUtilisateur.findByLogin("absent@test.fr")).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
            () -> service.findByUtilisateurLogin("absent@test.fr"));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }
}
