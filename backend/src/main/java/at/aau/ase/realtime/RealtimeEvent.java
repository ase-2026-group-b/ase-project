package at.aau.ase.realtime;

/**
 * Something that should be pushed to one user over the WebSocket connection.
 * Services publish it as a Spring application event, so they do not depend on WebSocket classes.
 *
 * @param userId      the only user who receives the payload
 * @param destination one of the queues defined in {@link WebSocketConfig}
 * @param payload     DTO that is sent as JSON
 */
public record RealtimeEvent(Long userId, String destination, Object payload) {
}
