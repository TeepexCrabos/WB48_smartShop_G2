package net.ent.etnc.smartshop.models.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import net.ent.etnc.smartshop.models.entities.common.AbstractPersistableWithIdSetter;
import net.ent.etnc.smartshop.models.entities.references.StatutCommande;
import org.hibernate.annotations.Check;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Commande d'un client. Le panier est une commande au statut PANIER (RG18).
 * Pour l'instant, la boutique s'en sert seulement pour compter les ventes (RG15) ;
 * les règles du panier et de la validation (RG18 à RG22) viendront avec la carte du panier.
 * La date de création est dateCreate, remplie par le socle.
 */
@Entity
@Table(name = "commande")
@Check(name = "ck___commande___date_validation", constraints = "statut <> 'VALIDEE' or date_validation is not null")
@NoArgsConstructor
public class Commande extends AbstractPersistableWithIdSetter<Long> {

    /** Statut. */
    @Getter
    @Setter
    @NotNull(message = "Le statut est obligatoire")
    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 30)
    private StatutCommande statut = StatutCommande.PANIER;

    /** Date de validation, vide tant que c'est un panier. */
    @Getter
    @Setter
    @Column(name = "date_validation")
    private LocalDate dateValidation;

    /** Client qui commande. */
    @Getter
    @NotNull(message = "Le client est obligatoire")
    @ManyToOne
    @JoinColumn(name = "id_utilisateur", nullable = false, foreignKey = @ForeignKey(name = "fk___commande___utilisateur"))
    private Utilisateur utilisateur;

    /** Lignes : enregistrées et supprimées avec la commande. */
    @OneToMany(mappedBy = "commande", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LigneCommande> lignes = new ArrayList<>();

    /**
     * Crée un panier vide.
     *
     * @param utilisateur client
     */
    public Commande(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
    }

    /**
     * @return lignes, en lecture seule (modifier avec ajouterConfiguration)
     */
    public List<LigneCommande> getLignes() {
        return Collections.unmodifiableList(lignes);
    }

    /**
     * Ajoute une configuration ; sans effet si elle est déjà dans la commande (RG19).
     *
     * @param configuration configuration déjà enregistrée
     */
    public void ajouterConfiguration(Configuration configuration) {
        boolean presente = lignes.stream()
                .anyMatch(l -> l.getConfiguration().getId().equals(configuration.getId()));
        if (!presente) {
            lignes.add(new LigneCommande(this, configuration));
        }
    }
}
