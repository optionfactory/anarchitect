package net.optionfactory.anarchitect.fixtures;

import jakarta.validation.Constraint;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.Set;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RequestBodyController {

    public record Payload(String name) {
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Target({ElementType.FIELD, ElementType.RECORD_COMPONENT})
    @Constraint(validatedBy = {})
    public @interface Iban {
    }

    public record Constrained(@NotNull String name) {
    }

    public record ConstrainedByTheProject(@Iban String iban) {
    }

    @PostMapping("/valid-without-constraints")
    public void validWithoutConstraints(@RequestBody @Valid Payload payload) {
    }

    @PostMapping("/constrained")
    public void constrained(@RequestBody @Valid Constrained payload) {
    }

    @PostMapping("/constrained-by-the-project")
    public void constrainedByTheProject(@RequestBody @Valid ConstrainedByTheProject payload) {
    }

    @PostMapping("/payload")
    public void payload(@RequestBody Payload payload) {
    }

    @PostMapping("/flag")
    public void flag(@RequestBody boolean flag) {
    }

    @PostMapping("/ids")
    public void ids(@RequestBody Set<Long> ids) {
    }
}
