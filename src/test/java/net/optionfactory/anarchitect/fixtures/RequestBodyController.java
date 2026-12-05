package net.optionfactory.anarchitect.fixtures;

import jakarta.validation.Constraint;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.io.InputStream;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.Set;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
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

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    @Constraint(validatedBy = {})
    public @interface Consistent {
    }

    @Consistent
    public record ConstrainedAsAWhole(String from, String to) {
    }

    @PostMapping("/constrained-as-a-whole")
    public void constrainedAsAWhole(@RequestBody @Valid ConstrainedAsAWhole payload) {
    }

    @PostMapping("/part")
    public void part(@RequestPart Payload payload) {
    }

    @PostMapping("/upload")
    public void upload(@RequestPart InputStream file) {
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
