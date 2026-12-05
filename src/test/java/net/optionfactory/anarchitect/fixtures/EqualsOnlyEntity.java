package net.optionfactory.anarchitect.fixtures;

import jakarta.persistence.Entity;

@Entity
public class EqualsOnlyEntity {

    @Override
    public boolean equals(Object other) {
        return other instanceof EqualsOnlyEntity;
    }
}
