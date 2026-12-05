package net.optionfactory.anarchitect.fixtures;

import java.util.List;

public class DeadCodeUser {

    public @interface Marker {

        String value();
    }

    public static void main(String[] args) {
        List.of("a").forEach(DeadCodeUser::usedByReference);
    }

    static void usedByReference(String value) {
    }

    static void unused() {
    }
}
