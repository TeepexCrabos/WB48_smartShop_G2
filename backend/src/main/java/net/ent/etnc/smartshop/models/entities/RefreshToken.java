package net.ent.etnc.smartshop.models.entities;

import net.ent.etnc.smartshop.models.entities.common.AbstractPersistableWithIdSetter;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;

/**
 * Refresh token (cours v5, version du prof) : permet d'obtenir un nouveau jeton JWT sans retaper le mot de passe.
 * Le token brut (UUID) n'est jamais stocke : seulement son empreinte SHA-256.
 * Chaque utilisation le revoque et en cree un nouveau de la meme famille (rotation) ;
 * un token deja revoque presente de nouveau = vol : toute la famille est revoquee.
 */
@Entity
@Table(name = "refresh_token",
        uniqueConstraints = @UniqueConstraint(name = "uk___refresh_token___token_hash", columnNames = {"token_hash"}),
        indexes = @Index(name = "idx___refresh_token___famille", columnList = "famille"))
@NoArgsConstructor
@ToString(callSuper = true, of = {"famille", "revoque"})
public class RefreshToken extends AbstractPersistableWithIdSetter<Long> {

    /** Empreinte SHA-256 (64 caracteres hexadecimaux) du token brut. */
    @Getter
    @Setter
    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    /** Proprietaire. */
    @Getter
    @Setter
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "utilisateur_id", nullable = false, foreignKey = @ForeignKey(name = "fk___refresh_token___utilisateur"))
    private Utilisateur utilisateur;

    /** Fin de validite, repoussee a chaque rotation (expiration glissante). */
    @Getter
    @Setter
    @Column(name = "expiration", nullable = false)
    private Instant expiration;

    /** Vrai une fois utilise (rotation) ou revoque (logout, vol). */
    @Getter
    @Setter
    @Column(name = "revoque", nullable = false)
    private boolean revoque;

    /** UUID commun a toute la chaine de rotation d'un meme login. */
    @Getter
    @Setter
    @Column(name = "famille", nullable = false, length = 36)
    private String famille;
}
