package net.optionfactory.anarchitect.crypto;

import com.tngtech.archunit.core.domain.JavaCodeUnit;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import java.util.Set;
import java.util.stream.Stream;
import net.optionfactory.anarchitect.invocations.Invocations;
import net.optionfactory.anarchitect.Checks.RuleTags;
import net.optionfactory.anarchitect.Checks.TaggedRule;
import net.optionfactory.anarchitect.Checks.ViolationType;
import net.optionfactory.anarchitect.naming.Names;

public class CryptoRules {

    private static final Set<String> WEAK_PASSWORD_ENCODERS = Set.of(
            "org.springframework.security.crypto.password.MessageDigestPasswordEncoder",
            "org.springframework.security.crypto.password.Md4PasswordEncoder",
            "org.springframework.security.crypto.password.LdapShaPasswordEncoder",
            "org.springframework.security.crypto.password.StandardPasswordEncoder",
            "org.springframework.security.crypto.password.NoOpPasswordEncoder"
    );

    public static TaggedRule weakDigestApisAreForbidden(String rootPackage) {
        final var rule = ArchRuleDefinition.codeUnits()
                .should(new ArchCondition<JavaCodeUnit>("not obtain weak password encoders") {

                    @Override
                    public void check(JavaCodeUnit codeUnit, ConditionEvents events) {
                        if (codeUnit.getModifiers().contains(JavaModifier.SYNTHETIC)) {
                            return;
                        }
                        // NoOpPasswordEncoder has no public constructor: it is obtained through getInstance()
                        final var obtained = Stream.concat(
                                Invocations.ofConstructors(codeUnit).stream(),
                                Invocations.ofMethods(codeUnit).stream().filter(call -> call.getTarget().getName().equals("getInstance")));
                        obtained.filter(call -> WEAK_PASSWORD_ENCODERS.contains(call.getTargetOwner().getName())).forEach(call -> {
                            events.add(SimpleConditionEvent.violated(codeUnit,
                                    "%s %s obtains weak password encoder %s: use BCrypt/PBKDF2/Argon2 in (%s:%d)"
                                            .formatted(Names.subjectOf(codeUnit), Names.describe(codeUnit, rootPackage), call.getTargetOwner().getSimpleName(), Names.sourceFileName(call), call.getLineNumber())));
                        });
                    }
                })
                .as("digest-based and plain text password encoders (MessageDigest, Md4, LdapSha, Standard, NoOp) are broken for security purposes: use BCrypt, PBKDF2 or Argon2")
                .allowEmptyShould(true);
        return TaggedRule.of(rule, ViolationType.FAILURE, RuleTags.ALL, RuleTags.RECOMMENDED);
    }

}
