package net.ent.etnc.smartshop.models.repository;

import net.ent.etnc.smartshop.models.entities.Socket;
import net.ent.etnc.smartshop.models.repository.commons.BaseRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Accès aux sockets en base.
 */
@Repository
public interface SocketRepository extends BaseRepository<Socket> {

    /**
     * @param libelle libelle cherché
     * @return l'élément, ou vide
     */
    Optional<Socket> findByLibelle(String libelle);
}
