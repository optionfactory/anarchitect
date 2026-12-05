package net.optionfactory.anarchitect.fixtures;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;

@FacadeStereotype
public class PersistenceFacade {

    private final SampleRepository repository = new SampleRepository();
    private final TransactionOperations transactions = action -> action.run();

    public PersistenceFacade() {
    }

    public void save() {
        repository.save();
    }

    @Transactional(propagation = Propagation.NEVER)
    public void neverOnPersistence() {
        repository.save();
    }

    @Transactional(propagation = Propagation.NEVER)
    public void neverWithItsOwnTransactions() {
        transactions.executeWithoutResult(() -> repository.save());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void mandatoryOnPersistence() {
        repository.save();
    }
}
