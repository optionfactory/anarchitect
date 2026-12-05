package net.optionfactory.anarchitect.fixtures;

import jakarta.persistence.EntityManager;

@FacadeStereotype
public class EntityManagerFacade {

    private final EntityManager entities;

    public EntityManagerFacade(EntityManager entities) {
        this.entities = entities;
    }

    public void query() {
        entities.flush();
    }
}
