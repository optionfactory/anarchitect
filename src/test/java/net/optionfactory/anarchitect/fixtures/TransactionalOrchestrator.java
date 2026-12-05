package net.optionfactory.anarchitect.fixtures;

@FacadeStereotype
public class TransactionalOrchestrator {

    public void orchestrate() {
        new PersistenceFacade().save();
    }
}
