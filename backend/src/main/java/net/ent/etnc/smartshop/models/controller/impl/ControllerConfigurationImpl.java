package net.ent.etnc.smartshop.models.controller.impl;

import lombok.RequiredArgsConstructor;
import net.ent.etnc.smartshop.dtos.ConfigDetailDto;
import net.ent.etnc.smartshop.dtos.ConfigResumeDto;
import net.ent.etnc.smartshop.dtos.assemblers.ConfigurationDtoAssembler;
import net.ent.etnc.smartshop.models.controller.ControllerConfiguration;
import net.ent.etnc.smartshop.models.entities.references.UsagePrincipal;
import net.ent.etnc.smartshop.models.services.ServiceConfiguration;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/**
 * Implémentation de {@link ControllerConfiguration}.
 */
@RestController
@RequiredArgsConstructor
public class ControllerConfigurationImpl implements ControllerConfiguration {

    /** Service des configurations. */
    private final ServiceConfiguration serviceConfiguration;

    /** Passage Configuration -> DTO. */
    private final ConfigurationDtoAssembler assembler;

    @Override
    public ResponseEntity<PagedModel<ConfigResumeDto>> rechercher(UsagePrincipal usage, BigDecimal budgetMax, Pageable pageable) {
        return ResponseEntity.ok(new PagedModel<>(
                serviceConfiguration.rechercher(usage, budgetMax, pageable).map(assembler::toResume)));
    }

    @Override
    public ResponseEntity<List<ConfigResumeDto>> findPromotions(int limite) {
        return ResponseEntity.ok(assembler.toResumes(serviceConfiguration.findPromotions(limite)));
    }

    @Override
    public ResponseEntity<List<ConfigResumeDto>> findMeilleuresVentes(int limite) {
        return ResponseEntity.ok(assembler.toResumes(serviceConfiguration.findMeilleuresVentes(limite)));
    }

    @Override
    public ResponseEntity<List<ConfigResumeDto>> findMieuxNotees(int limite) {
        return ResponseEntity.ok(assembler.toResumes(serviceConfiguration.findMieuxNotees(limite)));
    }

    @Override
    public ResponseEntity<ConfigDetailDto> findById(Long id) {
        return ResponseEntity.of(serviceConfiguration.findVisibleById(id).map(assembler::toDetail));
    }
}
