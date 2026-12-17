package net.ent.etnc.smartshop.models.repository;

import net.ent.etnc.smartshop.models.entities.RefreshToken;
import net.ent.etnc.smartshop.models.repository.commons.BaseRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

/**
 * Acces aux RefreshToken en base.
 */
@Repository
public interface RefreshTokenRepository extends BaseRepository<RefreshToken> {

    /**
     * @param tokenHash empreinte SHA-256 du token brut
     * @return le refresh token, ou vide
     */
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    /**
     * Revoque toute une famille (logout, ou vol detecte).
     *
     * @param famille UUID de la famille
     * @return nombre de tokens revoques
     */
    @Modifying
    @Query("update RefreshToken r set r.revoque = true where r.famille = :famille and r.revoque = false")
    int revoquerFamille(@Param("famille") String famille);

    /**
     * Supprime les tokens expires (purge planifiee).
     *
     * @param maintenant instant de reference
     * @return nombre de tokens supprimes
     */
    @Modifying
    @Query("delete from RefreshToken r where r.expiration < :maintenant")
    int supprimerExpires(@Param("maintenant") Instant maintenant);
}
