package net.optionfactory.anarchitect.persistence;

import com.tngtech.archunit.core.domain.JavaClass;

public class Repositories {

    /// Whether calling the type reads or writes the database: a `@Repository`, a Spring Data repository, a
    /// `*Repository` type one of those implements, or an `EntityManager` used directly.
    public static boolean isRepository(JavaClass type) {
        if (type.isMetaAnnotatedWith("org.springframework.stereotype.Repository")) {
            return true;
        }
        if (type.isAssignableTo("jakarta.persistence.EntityManager") || type.isAssignableTo("javax.persistence.EntityManager")) {
            return true;
        }
        if (type.isAssignableTo("org.springframework.data.repository.Repository")) {
            return true;
        }
        if (!type.getSimpleName().endsWith("Repository")) {
            return false;
        }
        return type.getAllSubclasses().stream()
                .anyMatch(impl -> impl.isMetaAnnotatedWith("org.springframework.stereotype.Repository")
                || impl.isAssignableTo("org.springframework.data.repository.Repository"));
    }
}
