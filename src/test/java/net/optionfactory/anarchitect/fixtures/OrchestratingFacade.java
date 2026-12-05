package net.optionfactory.anarchitect.fixtures;

@FacadeStereotype
public class OrchestratingFacade {

    public void orchestrate() {
        new PersistenceFacade().save();
    }
}
