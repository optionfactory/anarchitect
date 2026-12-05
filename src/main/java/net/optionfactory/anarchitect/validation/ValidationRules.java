package net.optionfactory.anarchitect.validation;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaParameter;
import com.tngtech.archunit.core.domain.JavaParameterizedType;
import com.tngtech.archunit.core.domain.JavaType;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.optionfactory.anarchitect.Checks.TaggedRule;
import net.optionfactory.anarchitect.Checks.ViolationType;
import net.optionfactory.anarchitect.naming.Names;

public class ValidationRules {

    public static TaggedRule controllersAreNotMetaAnnotatedWithValidated() {
        final var rule = ArchRuleDefinition.classes()
                .that().areMetaAnnotatedWith("org.springframework.stereotype.Controller")
                .and().areNotAnnotations()
                .should().notBeMetaAnnotatedWith("org.springframework.validation.annotation.Validated")
                .as("@Controllers should not be meta-annotated with @Validated: use spring unified method validation instead")
                .allowEmptyShould(true);
        return TaggedRule.recommended(rule, ViolationType.FAILURE);
    }

    public static TaggedRule noMethodValidationPostProcessorBeans() {
        final var rule = ArchRuleDefinition.methods()
                .that().haveRawReturnType("org.springframework.validation.beanvalidation.MethodValidationPostProcessor")
                .should().notBeAnnotatedWith("org.springframework.context.annotation.Bean")
                .as("MethodValidationPostProcessor @Bean should not be defined: rely on spring unified method validation instead")
                .allowEmptyShould(true);
        return TaggedRule.recommended(rule, ViolationType.FAILURE);
    }

    public static TaggedRule requestBodyIsValid(String rootPackage) {
        final var rule = ArchRuleDefinition
                .methods().that().areDeclaredInClassesThat().areMetaAnnotatedWith("org.springframework.stereotype.Controller")
                .should(new ArchCondition<>("have @Valid on the parameters bound from the request") {

                    @Override
                    public void check(JavaMethod method, ConditionEvents events) {
                        for (final var param : method.getParameters()) {
                            final var binding = bindingOf(param);
                            if (binding.isEmpty() || param.isAnnotatedWith("jakarta.validation.Valid") || !involvesProjectClasses(param.getType(), rootPackage)) {
                                continue;
                            }
                            events.add(SimpleConditionEvent.violated(method, "@%s parameter #%d (%s) without @Valid in %s".formatted(binding.get(), param.getIndex() + 1, param.getRawType().getSimpleName(), Names.describe(method, rootPackage))));
                        }
                    }

                })
                .as("@RequestBody, @RequestPart and @ModelAttribute parameters should be annotated with @Valid (unless no class of the project is involved: values, enums and library types have nothing to cascade into)")
                .allowEmptyShould(true);
        return TaggedRule.recommended(rule, ViolationType.FAILURE);
    }

    public static TaggedRule requestBodyTypesShouldDeclareConstraints(String rootPackage) {
        final var rule = ArchRuleDefinition.methods()
                .that().areDeclaredInClassesThat().areMetaAnnotatedWith("org.springframework.stereotype.Controller")
                .should(new ArchCondition<JavaMethod>("have @Valid parameters backed by constraint declarations") {

                    @Override
                    public void check(JavaMethod method, ConditionEvents events) {
                        for (final var param : method.getParameters()) {
                            final var binding = bindingOf(param);
                            if (binding.isEmpty() || !param.isAnnotatedWith("jakarta.validation.Valid") || declaresConstraints(param.getType(), new HashSet<>())) {
                                continue;
                            }
                            events.add(SimpleConditionEvent.violated(method,
                                    "@%s parameter #%d (%s) is @Valid but no constraint is declared in its type graph in %s"
                                            .formatted(binding.get(), param.getIndex() + 1, Names.simpleNameOf(param.getType().toErasure().getName()), Names.describe(method, rootPackage))));
                        }
                    }
                })
                .as("@Valid on @RequestBody, @RequestPart and @ModelAttribute types declaring no constraints has no effect: add constraints or drop @Valid")
                .allowEmptyShould(true);
        return TaggedRule.recommended(rule, ViolationType.WARNING);
    }

    private static final List<String> BINDINGS = List.of("RequestBody", "RequestPart", "ModelAttribute");

    /// The annotation that binds the parameter from the request, by simple name, if any.
    private static Optional<String> bindingOf(JavaParameter param) {
        return BINDINGS.stream().filter(binding -> param.isAnnotatedWith("org.springframework.web.bind.annotation." + binding)).findFirst();
    }

    /// Whether `@Valid` has something to cascade into: a class the project declares, as the type itself, as a type
    /// argument or as an array component. Values, enums and library types (`MultipartFile`, `Map<String, Object>`)
    /// carry no constraint the project could have declared, and the constraints put on the parameter itself are
    /// checked by method validation without `@Valid`.
    private static boolean involvesProjectClasses(JavaType type, String rootPackage) {
        return type.getAllInvolvedRawTypes().stream()
                .filter(raw -> !raw.isPrimitive() && !raw.isEnum())
                .anyMatch(raw -> rootPackage.isEmpty() ? !raw.getPackageName().startsWith("java.") : raw.getPackageName().startsWith(rootPackage));
    }

    private static boolean declaresConstraints(JavaType type, Set<String> visited) {
        final var typeName = type.getName();
        if (visited.contains(typeName)) {
            return false;
        }
        visited.add(typeName);
        if (type instanceof JavaParameterizedType ptype) {
            for (final var typeArgument : ptype.getActualTypeArguments()) {
                if (declaresConstraints(typeArgument, visited)) {
                    return true;
                }
            }
        }
        final var erasure = type.toErasure();
        if (erasure.getAnnotations().stream().anyMatch(a -> isConstraint(a.getRawType()))) {
            return true;
        }
        if (erasure.getAllMethods().stream().flatMap(m -> m.getAnnotations().stream()).anyMatch(a -> isConstraint(a.getRawType()))) {
            return true;
        }
        for (final var field : erasure.getAllFields()) {
            if (field.getAnnotations().stream().anyMatch(a -> isConstraint(a.getRawType()))) {
                return true;
            }
            if (declaresConstraints(field.getType(), visited)) {
                return true;
            }
        }
        return false;
    }

    /// The built-in constraints and the ones a project or a library defines are all marked `@Constraint`.
    private static boolean isConstraint(JavaClass annotation) {
        return annotation.isAnnotatedWith("jakarta.validation.Constraint");
    }

}
