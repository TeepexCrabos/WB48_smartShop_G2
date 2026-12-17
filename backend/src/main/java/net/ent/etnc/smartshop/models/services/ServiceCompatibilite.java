package net.ent.etnc.smartshop.models.services;

import net.ent.etnc.smartshop.models.entities.Configuration;

import java.util.List;

public interface ServiceCompatibilite {

    List<String> verifier(Configuration configuration);

    List<String> verifierPartielle(Configuration configuration);
}
