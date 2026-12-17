package net.ent.etnc.smartshop.models.services.impl;

import net.ent.etnc.smartshop.models.entities.RefreshToken;
import net.ent.etnc.smartshop.models.entities.Utilisateur;
import net.ent.etnc.smartshop.models.repository.RefreshTokenRepository;
import net.ent.etnc.smartshop.models.services.ServiceRefreshToken;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Implementation de {@link ServiceRefreshToken} : token brut = UUID, stocke en SHA-256, rotation a chaque usage.
 */
@Slf4j
@Service
@EnableScheduling
public class ServiceRefreshTokenImpl implements ServiceRefreshToken {

    /** Acces aux refresh tokens. */
    private final RefreshTokenRepository repository;

    /** Duree de vie d'un refresh token (app.jwt.refresh-expiration, 7 jours par defaut, comme le cours). */
    private final Duration duree;

    /**
     * @param repository acces aux refresh tokens
     * @param duree      duree de vie, lue dans application.yaml (ymljwt)
     */
    public ServiceRefreshTokenImpl(RefreshTokenRepository repository, @Value("${app.jwt.refresh-expiration:7d}") Duration duree) {
        this.repository = repository;
        this.duree = duree;
    }

    @Override
    @Transactional
    public String creer(Utilisateur utilisateur) {
        return enregistrer(utilisateur, UUID.randomUUID().toString());
    }

    @Override
    @Transactional(noRollbackFor = SessionInvalideException.class)
    public Rotation tourner(String brut) throws SessionInvalideException {
        RefreshToken token = repository.findByTokenHash(empreinte(brut))
                .orElseThrow(() -> new SessionInvalideException("Refresh token inconnu"));
        if (token.isRevoque()) {
            // deja utilise : quelqu'un d'autre a le token, on coupe toute la chaine
            log.warn("Refresh token reutilise : famille {} revoquee", token.getFamille());
            repository.revoquerFamille(token.getFamille());
            throw new SessionInvalideException("Refresh token deja utilise");
        }
        if (token.getExpiration().isBefore(Instant.now())) {
            throw new SessionInvalideException("Refresh token expire");
        }
        Utilisateur utilisateur = token.getUtilisateur();
        if (utilisateur == null) {
            throw new SessionInvalideException("Utilisateur supprime");
        }
        // RG3 : un compte désactivé ne doit pas prolonger sa session
        if (!utilisateur.isActif()) {
            throw new SessionInvalideException("Compte desactive");
        }
        token.setRevoque(true);
        repository.save(token);
        return new Rotation(utilisateur, enregistrer(utilisateur, token.getFamille()));
    }

    @Override
    @Transactional
    public void revoquer(String brut) {
        repository.findByTokenHash(empreinte(brut)).ifPresent(t -> repository.revoquerFamille(t.getFamille()));
    }

    /**
     * Purge chaque nuit (3 h) des tokens expires, revoques ou non (bonne pratique du cours :
     * sinon la table grossit sans fin). Un token expire est refuse de toute facon.
     */
    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void purger() {
        int n = repository.supprimerExpires(Instant.now());
        if (n > 0) {
            log.info("Refresh tokens expires supprimes : {}", n);
        }
    }

    /**
     * Cree et enregistre un token de la famille donnee.
     *
     * @param utilisateur proprietaire
     * @param famille     UUID de la famille
     * @return token brut
     */
    private String enregistrer(Utilisateur utilisateur, String famille) {
        String brut = UUID.randomUUID().toString();
        RefreshToken token = new RefreshToken();
        token.setTokenHash(empreinte(brut));
        token.setUtilisateur(utilisateur);
        token.setExpiration(Instant.now().plus(duree));
        token.setFamille(famille);
        repository.save(token);
        return brut;
    }

    /**
     * @param brut token brut
     * @return empreinte SHA-256 en hexadecimal (64 caracteres)
     */
    private static String empreinte(String brut) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(brut.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(h);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponible", e);
        }
    }
}
