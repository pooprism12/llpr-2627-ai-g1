// Enumeration for the kind of includes the parser recognizes
import java.util.Locale;

public enum Includes {
    // basic libraries
    T_STDIO, T_STDLIB, T_STRING, T_MATH, T_TIME, T_CTYPE, T_ASSERT, T_ERRNO, T_SIGNAL,
    // advanced libraries
    T_PTHREAD, T_SOCKET, T_NETINET, T_ARPA, T_SYS,
    // other libraries
    T_CUSTOM, T_UNKNOWN;

    /*
    @objective: Function that checks the include
    @parameters: Name of the include
    @return: Whether it is recognized or not
     */
    public static Includes fromName(String name) {
        String normalizedName = name.toUpperCase(Locale.ROOT);
        if (normalizedName.endsWith(".H")) {
            // Remove the ".H" so that it matched the tokens we wrote in the enum
            normalizedName = normalizedName.substring(0, normalizedName.length() - 2);
        }
        // Check if the normalized name matches any of the enum values
        try {
            return valueOf("T_" + normalizedName);
        } catch (IllegalArgumentException e) {
            return T_UNKNOWN;
        }
    }
}
