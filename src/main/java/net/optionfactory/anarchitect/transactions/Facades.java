package net.optionfactory.anarchitect.transactions;

import com.tngtech.archunit.core.domain.JavaMethod;
import java.util.List;
import net.optionfactory.anarchitect.invocations.Invocations;

public class Facades {

    /// The facades a method invokes, by simple name: its own class and the ones it extends do not count.
    public static List<String> invokedBy(JavaMethod method) {
        return Invocations.ofMethods(method).stream()
                .map(call -> call.getTargetOwner())
                .filter(target -> !target.equals(method.getOwner()))
                .filter(target -> !method.getOwner().isAssignableTo(target.getName()))
                .filter(target -> target.getSimpleName().endsWith("Facade"))
                .map(target -> target.getSimpleName())
                .distinct()
                .sorted()
                .toList();
    }
}
