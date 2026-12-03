package uno.controller;

import uno.model.Card;

import java.io.ObjectInputFilter;
import java.util.Set;

/**
 * One shared deserialization filter for both the host and the clients.
 *
 * <p>Only the exact classes our protocol sends are allowed. Anything else
 * a peer sends is rejected before it is created, so a modified client
 * cannot make the host build arbitrary JDK objects (for example, huge
 * hash maps).
 *
 * <p>Strings are not listed because Java reads them without a class check.
 *
 * <p>IMPORTANT: info.references() and info.streamBytes() are CUMULATIVE for the
 * whole lifetime of an ObjectInputStream, not per message. Limiting them on a
 * long-lived socket kills the connection after a handful of messages, so they
 * must NOT be used here. We only allow listed classes and cap depth/array size.
 */
public final class NetworkFilters {

    private static final int MAX_DEPTH = 10;
    private static final int MAX_ARRAY_LENGTH = 1000;

    private static final Set<String> ALLOWED_CLASSES = Set.of(
            // Our messages and the types inside them.
            PlayerAction.class.getName(),
            ActionType.class.getName(),
            NetworkResponse.class.getName(),
            NetworkResponse.ResponseType.class.getName(),
            GameStateMessage.class.getName(),
            MatchResultsMessage.class.getName(),
            MatchResultsMessage.Entry.class.getName(),
            Card.class.getName(),
            Card.Color.class.getName(),
            Card.Type.class.getName(),

            // JDK classes those messages are built from.
            "java.lang.Enum",
            "java.util.ArrayList",
            // List.copyOf / List.of lists are sent as a CollSer holding an
            // Object[] and are rebuilt as one of these two list classes.
            "java.util.CollSer",
            "java.util.ImmutableCollections$List12",
            "java.util.ImmutableCollections$ListN",
            "[Ljava.lang.Object;"
    );

    private NetworkFilters() {
    }

    /** The filter set on every input stream, on both the host and the clients. */
    public static ObjectInputFilter unoProtocolFilter() {
        return info -> {
            if (info.depth() > MAX_DEPTH
                    || info.arrayLength() > MAX_ARRAY_LENGTH) {
                return ObjectInputFilter.Status.REJECTED;
            }

            Class<?> type = info.serialClass();

            if (type == null) {
                return ObjectInputFilter.Status.UNDECIDED;
            }

            if (ALLOWED_CLASSES.contains(type.getName())) {
                return ObjectInputFilter.Status.ALLOWED;
            }

            System.err.println("Rejected serialized class: " + type.getName());
            return ObjectInputFilter.Status.REJECTED;
        };
    }
}
