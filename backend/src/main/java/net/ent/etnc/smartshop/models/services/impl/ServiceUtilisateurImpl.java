package net.ent.etnc.smartshop.models.services.impl;

import net.ent.etnc.smartshop.models.entities.Utilisateur;
import net.ent.etnc.smartshop.models.repository.UtilisateurRepository;
import net.ent.etnc.smartshop.models.services.ServiceUtilisateur;
import net.ent.etnc.smartshop.models.services.commons.AbstractService;
import net.ent.etnc.smartshop.models.services.exception.EmailDejaUtiliseException;
import net.ent.etnc.smartshop.models.services.exception.ServiceException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Implementation de {@link ServiceUtilisateur} : CRUD commun + unicite de l'e-mail + hachage du mot de passe.
 * Le mot de passe est recu en clair et toujours enregistre hache.
 */
@Service
public class ServiceUtilisateurImpl extends AbstractService<Utilisateur, UtilisateurRepository> implements ServiceUtilisateur {

    /** Hachage des mots de passe (bean de SecurityConfig). */
    private final PasswordEncoder passwordEncoder;

    /**
     * @param repository      acces aux utilisateurs
     * @param passwordEncoder hachage des mots de passe
     */
    public ServiceUtilisateurImpl(UtilisateurRepository repository, PasswordEncoder passwordEncoder) {
        super(repository);
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public Utilisateur create(Utilisateur entity) throws ServiceException {
        if (repository.findByEmail(entity.getEmail()).isPresent()) {
            throw new EmailDejaUtiliseException();
        }
        entity.setMotDePasse(passwordEncoder.encode(entity.getMotDePasse()));
        return super.create(entity);
    }

    @Override
    @Transactional
    public Utilisateur update(Utilisateur entity) throws ServiceException {
        Optional<Utilisateur> autre = repository.findByEmail(entity.getEmail());
        if (autre.isPresent() && !autre.get().getId().equals(entity.getId())) {
            throw new EmailDejaUtiliseException();
        }
        // un hash du PasswordEncoder commence par {id} (ex. {bcrypt}) : sinon c'est un nouveau mot de passe en clair
        if (!entity.getMotDePasse().startsWith("{")) {
            entity.setMotDePasse(passwordEncoder.encode(entity.getMotDePasse()));
        }
        return super.update(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Utilisateur> findByLogin(String login) {
        return repository.findByEmail(Utilisateur.normaliserEmail(login));
    }
}
