package net.optionfactory.anarchitect.transactions;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaCodeUnit;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.optionfactory.anarchitect.invocations.Invocations;

public class TxRequiringReachability {

    private record Reach(boolean repository, boolean eventPublication, boolean programmaticTransaction) {
    }

    private static final Reach NONE = new Reach(false, false, false);

    private final Map<String, Reach> cache = new ConcurrentHashMap<>();

    public boolean reachesRepository(JavaCodeUnit start) {
        return reach(start).repository();
    }

    public boolean reachesEventPublication(JavaCodeUnit start) {
        return reach(start).eventPublication();
    }

    /// Whether the code demarcates transactions itself, through `TransactionOperations` (`TransactionTemplate`).
    public boolean reachesProgrammaticTransaction(JavaCodeUnit start) {
        return reach(start).programmaticTransaction();
    }

    private Reach reach(JavaCodeUnit start) {
        return cache.computeIfAbsent(start.getDescription(), description -> compute(start));
    }

    private Reach compute(JavaCodeUnit start) {
        boolean repository = false;
        boolean eventPublication = false;
        boolean programmaticTransaction = false;
        final Set<String> visited = new HashSet<>();
        final Queue<JavaCodeUnit> queue = new ArrayDeque<>();
        visited.add(start.getDescription());
        queue.add(start);
        while (!queue.isEmpty() && !(repository && eventPublication && programmaticTransaction)) {
            final var current = queue.poll();
            for (final var call : Invocations.ofMethods(current)) {
                final var target = call.getTarget().resolveMember().orElse(null);
                if (target == null) {
                    continue;
                }
                repository |= isRepository(target.getOwner());
                eventPublication |= isEventPublication(call.getTarget().getName(), call.getTarget().getOwner());
                programmaticTransaction |= target.getOwner().isAssignableTo("org.springframework.transaction.support.TransactionOperations");
                if (visited.add(target.getDescription())) {
                    queue.add(target);
                }
                for (final var implementation : implementationsOf(target)) {
                    if (visited.add(implementation.getDescription())) {
                        queue.add(implementation);
                    }
                }
            }
        }
        return new Reach(repository, eventPublication, programmaticTransaction);
    }

    /// An abstract method runs as one of its implementations: a template method loading its entities through
    /// an abstract hook reaches whatever the subclasses reach.
    private static List<JavaMethod> implementationsOf(JavaCodeUnit target) {
        if (!(target instanceof JavaMethod method) || !method.getModifiers().contains(JavaModifier.ABSTRACT)) {
            return List.of();
        }
        final var parameterTypes = method.getRawParameterTypes().stream().map(JavaClass::getName).toArray(String[]::new);
        return method.getOwner().getAllSubclasses().stream()
                .flatMap(subclass -> subclass.tryGetMethod(method.getName(), parameterTypes).stream())
                .toList();
    }

    private static boolean isRepository(JavaClass owner) {
        if (owner.isMetaAnnotatedWith("org.springframework.stereotype.Repository")) {
            return true;
        }
        if (owner.isAssignableTo("jakarta.persistence.EntityManager") || owner.isAssignableTo("javax.persistence.EntityManager")) {
            return true;
        }
        if (owner.isAssignableTo("org.springframework.data.repository.Repository")) {
            return true;
        }
        if (!owner.getSimpleName().endsWith("Repository")) {
            return false;
        }
        return owner.getAllSubclasses().stream()
                .anyMatch(impl -> impl.isMetaAnnotatedWith("org.springframework.stereotype.Repository")
                || impl.isAssignableTo("org.springframework.data.repository.Repository"));
    }

    private static boolean isEventPublication(String methodName, JavaClass owner) {
        return methodName.equals("publishEvent") && owner.isAssignableTo("org.springframework.context.ApplicationEventPublisher");
    }

}
