package org.springframework.security.crypto.password;

public class NoOpPasswordEncoder {

    public static NoOpPasswordEncoder getInstance() {
        return new NoOpPasswordEncoder();
    }
}
