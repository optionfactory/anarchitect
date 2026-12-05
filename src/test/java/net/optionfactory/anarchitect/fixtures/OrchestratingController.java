package net.optionfactory.anarchitect.fixtures;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrchestratingController {

    @PostMapping("/two-facades")
    public void twoFacades() {
        new PersistenceFacade().save();
        new NeverFacade().marked();
    }

    @PostMapping("/one-facade")
    public void oneFacade() {
        new PersistenceFacade().save();
    }
}
