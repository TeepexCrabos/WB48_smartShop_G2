package net.ent.etnc.smartshop.models.entities.references;

/**
 * Roles des utilisateurs, du plus faible au plus fort : chaque role a aussi les droits du role precedent
 * (hierarchie construite par SecurityConfig.roleHierarchy).
 */
public enum Role {
    /** Client connecté (VISITEUR dans le kit, renommé : voir CHOIX.md). */
    CLIENT(null),
    /** ADMIN. */
    ADMIN(CLIENT),
    ;

    /** Role juste en dessous, ou null pour le plus faible. */
    private final Role rolePrecedent;

    /**
     * @param rolePrecedent role juste en dessous
     */
    Role(Role rolePrecedent) {
        this.rolePrecedent = rolePrecedent;
    }

    /**
     * @return role juste en dessous, ou null
     */
    public Role getRolePrecedent() {
        return rolePrecedent;
    }

    /**
     * @param roleDemande role exige
     * @return vrai si ce role est le role demande ou un role au-dessus
     */
    public boolean hasRole(Role roleDemande) {
        if (roleDemande == null) {
            return false;
        }
        for (Role r = this; r != null; r = r.rolePrecedent) {
            if (r == roleDemande) {
                return true;
            }
        }
        return false;
    }
}
