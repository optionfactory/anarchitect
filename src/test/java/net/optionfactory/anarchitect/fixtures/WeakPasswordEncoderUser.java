package net.optionfactory.anarchitect.fixtures;

import org.springframework.security.crypto.password.MessageDigestPasswordEncoder;
import org.springframework.security.crypto.password.NoOpPasswordEncoder;

public class WeakPasswordEncoderUser {

    public Object digest() {
        return new MessageDigestPasswordEncoder("MD5");
    }

    public Object plainText() {
        return NoOpPasswordEncoder.getInstance();
    }
}
