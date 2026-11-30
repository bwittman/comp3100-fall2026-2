package uno.controller;

import java.io.ObjectInputFilter;

/**
 * One shared deserialization filter for both the host and the clients.
 *
 * <p>IMPORTANT: info.references() and info.streamBytes() are CUMULATIVE for the
 * whole lifetime of an ObjectInputStream, not per message. Limiting them on a
 * long-lived socket kills the connection after a handful of messages, so they
 * must NOT be used here. We only whitelist classes and cap depth/array size.
 */
public final class NetworkFilters {

    private NetworkFilters() {
    }

    public static ObjectInputFilter unoProtocolFilter() {
        return info -> {
            if (info.depth() > 10 || info.arrayLength() > 1000) {
                return ObjectInputFilter.Status.REJECTED;
            }

            Class<?> type = info.serialClass();

            if (type == null) {
                return ObjectInputFilter.Status.UNDECIDED;
            }

            String className = type.getName();

            // Safely allow all classes within the project and standard Java libraries
            if (className.startsWith("uno.") ||
                    className.startsWith("java.lang.") ||
                    className.startsWith("java.util.") ||
                    className.startsWith("[Ljava.lang.") ||
                    className.startsWith("[Ljava.util.") ||
                    className.startsWith("[Luno.")) {
                return ObjectInputFilter.Status.ALLOWED;
            }

            System.err.println("Rejected serialized class: " + className);
            return ObjectInputFilter.Status.REJECTED;
        };
    }
}