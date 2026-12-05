package net.optionfactory.anarchitect.fixtures;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

public class SelfInvoking {

    @Transactional
    public void transactionalMethod() {
    }

    public void caller() {
        transactionalMethod();
    }

    @Transactional
    public void callerInTheSameTransaction() {
        transactionalMethod();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void inItsOwnTransaction() {
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void callerExpectingAnotherTransaction() {
        inItsOwnTransaction();
    }
}
