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
        try {
            // Locale.ROOT is for case-insensitive comparison
            // gets the value of the enum based on the name of the "include",
            // in case it is not recognized then returns an error
            return valueOf("T_" + name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return T_UNKNOWN;
        }
    }
}
