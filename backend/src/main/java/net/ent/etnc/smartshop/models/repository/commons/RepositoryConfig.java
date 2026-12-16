package net.ent.etnc.smartshop.models.repository.commons;


import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Branche BaseRepositoryImpl (soft delete, restauration) sous tous les repositories de net.ent.etnc.smartshop.models.
 * Si l'application porte deja {@code @EnableJpaRepositories(repositoryBaseClass = BaseRepositoryImpl.class)}
 * (comme dans le cours v4), supprimer cette classe : deux declarations creeraient chaque repository deux fois.
 */
@Configuration
@EnableJpaRepositories(basePackages = "net.ent.etnc.smartshop.models", repositoryBaseClass = BaseRepositoryImpl.class)
public class RepositoryConfig {
}
