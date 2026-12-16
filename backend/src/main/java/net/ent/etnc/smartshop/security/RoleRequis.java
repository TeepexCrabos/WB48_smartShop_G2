package net.ent.etnc.smartshop.security;

import net.ent.etnc.smartshop.models.entities.references.Role;
import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Role minimum pour appeler un endpoint (abreviation rr sur une methode d'un controller).
 * Grace a la hierarchie des roles, un role superieur passe aussi.
 * Meta-annotation de PreAuthorize : {value} est remplace par le nom du role
 * (bean AnnotationTemplateExpressionDefaults de SecurityConfig).
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@PreAuthorize("hasRole('{value}')")
public @interface RoleRequis {

    /**
     * @return role minimum
     */
    Role value();
}
