package net.optionfactory.anarchitect.fixtures;

import org.springframework.data.repository.Repository;

public interface SampleDataRepository extends Repository<SampleEntity, Long> {

    void save();
}
