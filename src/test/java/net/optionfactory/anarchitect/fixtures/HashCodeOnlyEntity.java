package net.optionfactory.anarchitect.fixtures;

import jakarta.persistence.Entity;

@Entity
public class HashCodeOnlyEntity {

    @Override
    public int hashCode() {
        return 1;
    }
}
