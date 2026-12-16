package net.ent.etnc.smartshop.security;

import net.ent.etnc.smartshop.models.entities.Utilisateur;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Point d'extension du login : chaque bean qui l'implemente complete la reponse d'un login reussi
 * (Refresh Token ETNC y pose le cookie du refresh token). Sans bean, le login ne change pas.
 */
public interface ComplementLogin {

    /**
     * @param utilisateur utilisateur qui vient de se connecter
     * @param response    reponse HTTP du login
     */
    void completer(Utilisateur utilisateur, HttpServletResponse response);
}
