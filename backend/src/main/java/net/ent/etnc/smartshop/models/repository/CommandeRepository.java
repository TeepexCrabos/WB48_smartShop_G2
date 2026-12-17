package net.ent.etnc.smartshop.models.repository;

import net.ent.etnc.smartshop.models.entities.Commande;
import net.ent.etnc.smartshop.models.repository.commons.BaseRepository;
import org.springframework.stereotype.Repository;

/**
 * Accès aux commandes en base (le panier est une commande au statut PANIER).
 * Les lignes de commande sont enregistrées avec leur commande (cascade sur Commande.lignes).
 */
@Repository
public interface CommandeRepository extends BaseRepository<Commande> {
}
