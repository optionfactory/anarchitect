package net.optionfactory.anarchitect.invocations;

import com.tngtech.archunit.core.domain.JavaCodeUnit;
import com.tngtech.archunit.core.domain.JavaCodeUnitAccess;
import java.util.List;
import java.util.stream.Stream;

/// What a code unit invokes: the methods and constructors it calls and the ones it passes as method references
/// (`String::toLowerCase`, `this::save`, `Date::new`), which run just the same.
public class Invocations {

    public static List<JavaCodeUnitAccess<?>> ofMethods(JavaCodeUnit codeUnit) {
        return Stream.<JavaCodeUnitAccess<?>>concat(codeUnit.getMethodCallsFromSelf().stream(), codeUnit.getMethodReferencesFromSelf().stream()).toList();
    }

    public static List<JavaCodeUnitAccess<?>> ofConstructors(JavaCodeUnit codeUnit) {
        return Stream.<JavaCodeUnitAccess<?>>concat(codeUnit.getConstructorCallsFromSelf().stream(), codeUnit.getConstructorReferencesFromSelf().stream()).toList();
    }
}
