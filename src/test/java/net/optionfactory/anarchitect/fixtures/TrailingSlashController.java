package net.optionfactory.anarchitect.fixtures;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TrailingSlashController {

    @PostMapping("/trailing/")
    public void trailing() {
    }
}
