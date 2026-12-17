package net.ent.etnc.smartshop.models.controller.impl;

import lombok.RequiredArgsConstructor;
import net.ent.etnc.smartshop.dtos.admin.*;
import net.ent.etnc.smartshop.models.controller.ControllerAdmin;
import net.ent.etnc.smartshop.models.services.ServiceAdministration;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Implémentation de {@link ControllerAdmin} : le controller ne fait que traduire en réponses HTTP,
 * les règles sont dans {@link ServiceAdministration}.
 */
@RestController
@RequiredArgsConstructor
public class ControllerAdminImpl implements ControllerAdmin {

    private final ServiceAdministration serviceAdministration;

    @Override
    public ResponseEntity<List<ReferenceDto>> marques() {
        return ResponseEntity.ok(serviceAdministration.marques());
    }

    @Override
    public ResponseEntity<List<ReferenceDto>> sockets() {
        return ResponseEntity.ok(serviceAdministration.sockets());
    }

    @Override
    public ResponseEntity<List<PieceAdminDto>> pieces() {
        return ResponseEntity.ok(serviceAdministration.pieces());
    }

    @Override
    public ResponseEntity<PieceAdminDto> piece(Long id) {
        return ResponseEntity.of(serviceAdministration.piece(id));
    }

    @Override
    public ResponseEntity<PieceAdminDto> creerPiece(PieceAdminDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(serviceAdministration.creerPiece(dto));
    }

    @Override
    public ResponseEntity<PieceAdminDto> modifierPiece(Long id, PieceAdminDto dto) {
        return ResponseEntity.of(serviceAdministration.modifierPiece(id, dto));
    }

    @Override
    public ResponseEntity<SuppressionPieceDto> supprimerPiece(Long id) {
        return ResponseEntity.of(serviceAdministration.supprimerPiece(id));
    }

    @Override
    public ResponseEntity<PieceAdminDto> restaurerPiece(Long id) {
        return ResponseEntity.of(serviceAdministration.restaurerPiece(id));
    }

    @Override
    public ResponseEntity<List<ConfigAdminDto>> configurations() {
        return ResponseEntity.ok(serviceAdministration.configurations());
    }

    @Override
    public ResponseEntity<ConfigAdminDto> configuration(Long id) {
        return ResponseEntity.of(serviceAdministration.configuration(id));
    }

    @Override
    public ResponseEntity<ConfigAdminDto> creerConfiguration(ConfigAdminDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(serviceAdministration.creerConfiguration(dto));
    }

    @Override
    public ResponseEntity<ConfigAdminDto> modifierConfiguration(Long id, ConfigAdminDto dto) {
        return ResponseEntity.of(serviceAdministration.modifierConfiguration(id, dto));
    }

    @Override
    public ResponseEntity<Void> supprimerConfiguration(Long id) {
        return serviceAdministration.supprimerConfiguration(id)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }

    @Override
    public ResponseEntity<ConfigAdminDto> restaurerConfiguration(Long id) {
        return ResponseEntity.of(serviceAdministration.restaurerConfiguration(id));
    }

    @Override
    public ResponseEntity<List<CommandeAdminDto>> commandes() {
        return ResponseEntity.ok(serviceAdministration.commandesValidees());
    }

    @Override
    public ResponseEntity<List<UtilisateurAdminDto>> utilisateurs() {
        return ResponseEntity.ok(serviceAdministration.utilisateurs());
    }

    @Override
    public ResponseEntity<UtilisateurAdminDto> changerActif(Long id, ActifDto dto, Authentication authentication) {
        return ResponseEntity.of(serviceAdministration.changerActif(id, dto.getActif(), authentication.getName()));
    }
}
