package net.optionfactory.anarchitect.fixtures;

@NeverStereotype
public class StereotypedNeverFacade {

    private final SampleRepository repository = new SampleRepository();

    public void idle() {
    }

    public void persists() {
        repository.save();
    }
}
