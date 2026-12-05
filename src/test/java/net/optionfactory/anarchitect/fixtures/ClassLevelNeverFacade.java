package net.optionfactory.anarchitect.fixtures;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Transactional(propagation = Propagation.NEVER)
public class ClassLevelNeverFacade {

    private final SampleRepository repository = new SampleRepository();

    public void idle() {
    }

    public void persists() {
        repository.save();
    }

    @Transactional
    public void persistsInItsOwnTransaction() {
        repository.save();
    }
}
