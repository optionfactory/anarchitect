package net.optionfactory.anarchitect.fixtures;

import java.util.Set;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RequestBodyController {

    public record Payload(String name) {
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
