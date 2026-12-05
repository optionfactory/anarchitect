package net.optionfactory.anarchitect.cycles;

import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import com.tngtech.archunit.library.dependencies.SlicesRuleDefinition;
import net.optionfactory.anarchitect.Checks.TaggedRule;
import net.optionfactory.anarchitect.Checks.ViolationType;

public class CyclesRules {

    /// A slice is a package directly under the root, with everything below it: the packages inside a feature may
    /// depend on each other, the features may not depend on each other in a circle.
    public static TaggedRule noCycles(String rootPackage) {
        final var inner = SlicesRuleDefinition
                .slices().matching(rootPackage.isEmpty() ? "(*).." : "%s.(*)..".formatted(rootPackage))
                .should().beFreeOfCycles()
                .allowEmptyShould(true);
        final var rule = ShortDescriptionPackageCycleRule.shorten(inner);
        return TaggedRule.additional(rule, ViolationType.FAILURE);
    }
}
