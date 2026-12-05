package net.optionfactory.anarchitect.fixtures;

import org.hibernate.annotations.JdbcTypeCode;

public class JsonbOwner {

    public record Value(String name) {
    }

    public static class Identity {

        public String name;
    }

    // org.hibernate.type.SqlTypes.JSON
    @JdbcTypeCode(3001)
    public Value comparedByValue;

    @JdbcTypeCode(3001)
    public Identity comparedByIdentity;
}
