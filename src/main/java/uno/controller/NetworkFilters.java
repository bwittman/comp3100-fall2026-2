package uno.controller;

import java.io.ObjectInputFilter;
import java.util.ArrayList;

/**
 * One shared deserialization filter for both the host and the clients.
 *
 * IMPORTANT: info.references() and info.streamBytes() are CUMULATIVE for the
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
                System.err.println("Rejected serialized data: depth="
                        + info.depth() + " arrayLength=" + info.arrayLength());
                return ObjectInputFilter.Status.REJECTED;
            }

            Class<?> type = info.serialClass();

            // Primitives / back-references: nothing to check.
            if (type == null) {
                return ObjectInputFilter.Status.UNDECIDED;
            }

            if (type == NetworkMessage.class
                    || type == NetworkMessage.Type.class
                    || type == Enum.class
                    || type == String.class
                    || type == ArrayList.class) {
                return ObjectInputFilter.Status.ALLOWED;
            }

            // Newer JDKs serialize ArrayList through an Object[] internally.
            if (type.isArray()) {
                Class<?> component = type.getComponentType();
                if (component == Object.class || component == String.class) {
                    return ObjectInputFilter.Status.ALLOWED;
                }
            }

            System.err.println("Rejected serialized class: " + type.getName());
            return ObjectInputFilter.Status.REJECTED;
        };
    }
}