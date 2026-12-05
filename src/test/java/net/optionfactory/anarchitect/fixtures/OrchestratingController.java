package net.optionfactory.anarchitect.fixtures;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrchestratingController {

    @PostMapping("/two-facades")
    public void twoFacades() {
        new PersistenceFacade().save();
        new NeverFacade().marked();
    }

    @PostMapping("/same-facade-twice")
    public void sameFacadeTwice() {
        new PersistenceFacade().save();
        saveAgain();
    }

    private void saveAgain() {
        new PersistenceFacade().save();
    }

    @PostMapping("/one-facade")
    public void oneFacade() {
        new PersistenceFacade().save();
    }

    @GetMapping("/reads")
    public void reads() {
        new PersistenceFacade().save();
        new NeverFacade().marked();
    }
}
