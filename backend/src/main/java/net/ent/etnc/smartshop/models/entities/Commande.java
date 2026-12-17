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
 * Les règles du panier et de la validation (RG18 à RG22) sont dans ServicePanierImpl.
 * La date de création est dateCreate, remplie par le socle.
 */
@Entity
// Index unique partiel : un seul panier par client (RG18), mais autant de commandes validées qu'on veut.
// Parenthèses autour de la colonne : sans elles, Hibernate écrit une contrainte, qui n'accepte pas « where »
@Table(name = "commande", indexes = @Index(name = "uk___commande___panier", columnList = "(id_utilisateur)",
        unique = true, options = "where statut = 'PANIER'"))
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
     * @return lignes, en lecture seule (modifier avec ajouterConfiguration et retirerConfiguration)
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

    /**
     * Retire une configuration ; sans effet si elle n'est pas dans la commande.
     *
     * @param idConfiguration id de la configuration
     */
    public void retirerConfiguration(Long idConfiguration) {
        lignes.removeIf(l -> l.getConfiguration().getId().equals(idConfiguration));
    }
}
