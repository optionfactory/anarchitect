package net.optionfactory.anarchitect.web;

import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaCodeUnit;
import com.tngtech.archunit.core.domain.JavaEnumConstant;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvent;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.optionfactory.anarchitect.invocations.Invocations;
import net.optionfactory.anarchitect.Checks.TaggedRule;
import net.optionfactory.anarchitect.Checks.ViolationType;
import net.optionfactory.anarchitect.naming.Names;
import net.optionfactory.anarchitect.persistence.Repositories;

public class WebRules {

    private static final String REQUEST_MAPPING = "org.springframework.web.bind.annotation.RequestMapping";

    public static TaggedRule requestMappingMethodsShouldBePublic() {
        final var rule = ArchRuleDefinition.methods()
                .that().areMetaAnnotatedWith("org.springframework.web.bind.annotation.RequestMapping")
                .should().bePublic()
                .as("@RequestMapping methods should be public: spring dispatches to public handlers")
                .allowEmptyShould(true);
        return TaggedRule.recommended(rule, ViolationType.FAILURE);
    }

    public static TaggedRule controllersShouldNotCallRepositories(String rootPackage) {
        final var rule = ArchRuleDefinition.methods()
                .that().areDeclaredInClassesThat().areMetaAnnotatedWith("org.springframework.stereotype.Controller")
                .should(new ArchCondition<JavaMethod>("not call repositories directly") {

                    @Override
                    public void check(JavaMethod method, ConditionEvents events) {
                        final var repositories = Invocations.ofMethods(method).stream()
                                .map(call -> call.getTargetOwner())
                                .filter(Repositories::isRepository)
                                .map(owner -> owner.getSimpleName())
                                .distinct()
                                .sorted()
                                .toList();
                        if (repositories.isEmpty()) {
                            return;
                        }
                        events.add(SimpleConditionEvent.violated(method,
                                "Controller %s calls %s: route through a facade to keep the transaction boundary"
                                        .formatted(Names.describe(method, rootPackage), String.join(", ", repositories))));
                    }
                })
                .as("@Controllers should not call repositories directly (@Repository beans, Spring Data repositories, EntityManager): route through a facade to keep the transaction boundary")
                .allowEmptyShould(true);
        return TaggedRule.recommended(rule, ViolationType.FAILURE);
    }

    public static TaggedRule requestMappingShouldDeclareHttpMethod(String rootPackage) {
        final var rule = ArchRuleDefinition.methods()
                .that().areDeclaredInClassesThat().areMetaAnnotatedWith("org.springframework.stereotype.Controller")
                .should(new ArchCondition<JavaMethod>("declare an http method") {

                    @Override
                    public void check(JavaMethod method, ConditionEvents events) {
                        if (!method.isAnnotatedWith("org.springframework.web.bind.annotation.RequestMapping")) {
                            return;
                        }
                        final var annotation = method.getAnnotationOfType("org.springframework.web.bind.annotation.RequestMapping");
                        final var httpMethods = annotation.get("method");
                        if (httpMethods.isPresent() && httpMethods.get() instanceof Object[] methods && methods.length > 0) {
                            return;
                        }
                        events.add(SimpleConditionEvent.violated(method,
                                "@RequestMapping without 'method' accepts every http verb in %s: be explicit (it is also a csrf surface)"
                                        .formatted(Names.describe(method, rootPackage))));
                    }
                })
                .as("@RequestMapping methods should declare an http method: without it the endpoint accepts every verb (also a csrf surface)")
                .allowEmptyShould(true);
        return TaggedRule.recommended(rule, ViolationType.FAILURE);
    }

    public static TaggedRule facadesCallsPerControllerMethod(String rootPackage) {
        final var rule = ArchRuleDefinition
                .methods().that().areDeclaredInClassesThat().areMetaAnnotatedWith("org.springframework.stereotype.Controller")
                .should(new ArchCondition<>("make at most one Facade call when handling a write") {

                    @Override
                    public void check(JavaMethod method, ConditionEvents events) {
                        if (!handlesWrites(method)) {
                            return;
                        }
                        final var calls = facadeCallsOf(method);
                        if (calls.size() <= 1) {
                            return;
                        }
                        events.add(SimpleConditionEvent.violated(method,
                                "Controller %s handles a write with %d Facade calls (%s): each call is a transaction of its own, a write should be one"
                                        .formatted(Names.describe(method, rootPackage), calls.size(), String.join(", ", calls))));
                    }
                })
                .as("@Controllers should handle a write (POST, PUT, PATCH, DELETE) with at most one Facade call, to keep it in one transaction; handlers of reads are not limited")
                .allowEmptyShould(true);
        return TaggedRule.recommended(rule, ViolationType.FAILURE);
    }

    private static final Set<String> READ_VERBS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");

    /// Whether the method is a handler mapped to a verb that changes state. A mapping that names no verb accepts
    /// all of them, writes included.
    private static boolean handlesWrites(JavaMethod method) {
        for (final var annotation : method.getAnnotations()) {
            final Optional<? extends JavaAnnotation<?>> mapping = annotation.getRawType().getName().equals(REQUEST_MAPPING)
                    ? Optional.of(annotation)
                    : annotation.getRawType().tryGetAnnotationOfType(REQUEST_MAPPING);
            if (mapping.isEmpty()) {
                continue;
            }
            final var verbs = mapping.get().get("method")
                    .map(declared -> Stream.of((Object[]) declared).map(verb -> ((JavaEnumConstant) verb).name()).toList())
                    .orElse(List.of());
            if (verbs.isEmpty() || !READ_VERBS.containsAll(verbs)) {
                return true;
            }
        }
        return false;
    }

    /// Every call to a facade the handler makes, one entry per call, its own or made by the methods of its class it
    /// goes through.
    private static List<String> facadeCallsOf(JavaMethod handler) {
        final var calls = new ArrayList<String>();
        final var visited = new HashSet<String>();
        final var queue = new ArrayDeque<JavaCodeUnit>();
        visited.add(handler.getDescription());
        queue.add(handler);
        while (!queue.isEmpty()) {
            for (final var call : Invocations.ofMethods(queue.poll())) {
                if (call.getTargetOwner().getSimpleName().endsWith("Facade")) {
                    calls.add("%s.%s".formatted(call.getTargetOwner().getSimpleName(), call.getTarget().getName()));
                    continue;
                }
                final var target = call.getTarget().resolveMember().orElse(null);
                if (target != null && target.getOwner().equals(handler.getOwner()) && !target.getModifiers().contains(JavaModifier.SYNTHETIC) && visited.add(target.getDescription())) {
                    queue.add(target);
                }
            }
        }
        return calls.stream().sorted().toList();
    }

    public static TaggedRule controllerEndpointsHaveConsistentTrailingSlashes() {
        final var rule = ArchRuleDefinition
                .methods().that().areDeclaredInClassesThat().areMetaAnnotatedWith("org.springframework.stereotype.Controller")
                .should(new ArchCondition<>("have consistent trailing slashes (either all or none end in '/')") {

                    private final List<ConditionEvent> withSlash = new ArrayList<>();
                    private final List<ConditionEvent> withoutSlash = new ArrayList<>();

                    @Override
                    public void check(JavaMethod method, ConditionEvents events) {
                        if (!method.isMetaAnnotatedWith("org.springframework.web.bind.annotation.RequestMapping")) {
                            return;
                        }
                        method.getAnnotations().stream()
                                .filter(a -> a.getRawType().getName().endsWith("Mapping"))
                                .flatMap(a -> controllerPaths(a))
                                .filter(v -> v != null)
                                .filter(path -> !path.equals("/") && !path.isEmpty())
                                .filter(path -> !path.endsWith("**"))
                                .filter(path -> !path.startsWith("/actuator"))
                                .forEach(path -> {
                                    final var hasTrailingSlash = path.endsWith("/");
                                    final var coll = hasTrailingSlash ? withSlash : withoutSlash;
                                    coll.add(SimpleConditionEvent.violated(method, "@Controller path with%s trailing slash: '%s' in %s".formatted(hasTrailingSlash ? "" : "out", path, method.getDescription())));
                                });
                    }

                    private Stream<String> controllerPaths(JavaAnnotation<JavaMethod> a) {
                        final var values = (String[]) a.get("value").orElse(new String[0]);
                        final var paths = (String[]) a.get("path").orElse(new String[0]);
                        return Stream.concat(Stream.of(values), Stream.of(paths));
                    }

                    @Override
                    public void finish(ConditionEvents events) {
                        if (withSlash.isEmpty() || withoutSlash.isEmpty()) {
                            return;
                        }
                        final var majority = withoutSlash.size() > withSlash.size() ? withoutSlash : withSlash;
                        final var minority = withoutSlash.size() > withSlash.size() ? withSlash : withoutSlash;
                        events.add(SimpleConditionEvent.violated(null, "%s @Controllers use a different trailing slash convention than:".formatted(majority.size())));
                        minority.forEach(events::add);
                    }
                })
                .as("@Controllers endpoints should consistently either all end with a slash or all NOT end with a slash")
                .allowEmptyShould(true);
        return TaggedRule.additional(rule, ViolationType.FAILURE);
    }

    public static TaggedRule doubleCheckControllerMethodsReturningString() {
        final var rule = ArchRuleDefinition
                .methods().that().areDeclaredInClassesThat().areMetaAnnotatedWith("org.springframework.web.bind.annotation.ResponseBody")
                .or().areMetaAnnotatedWith("org.springframework.web.bind.annotation.ResponseBody")
                .should().notHaveRawReturnType(String.class)
                .as("double check @ResponseBody controller methods returning String: they serialize as text/plain or application/json depending on media type negotiation")
                .allowEmptyShould(true);
        return TaggedRule.additional(rule, ViolationType.WARNING);
    }

}
