import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.io.IOException;

public class PatientEventHandler
        extends TextWebSocketHandler
        implements AutoCloseable {

    private final ConcurrentHashMap<String, WebSocketSession>
        sessions = new ConcurrentHashMap<>();

    private final AtomicLong eventCount =
        new AtomicLong();

    private final ExecutorService broadcaster =
        Executors.newSingleThreadExecutor(r -> {
            Thread thread = new Thread(
                r, "SmartER-Event-Broadcaster"
            );
            thread.setDaemon(true);
            return thread;
        });

    private final java.util.concurrent.ScheduledExecutorService guard = Executors.newSingleThreadScheduledExecutor(r -> { Thread t=new Thread(r,"SmartER-Session-Guard"); t.setDaemon(true); return t; });
    public PatientEventHandler() { guard.scheduleWithFixedDelay(() -> sessions.forEach((id,session) -> { if(!valid(session)) removeSession(id); }), 2, 2, java.util.concurrent.TimeUnit.SECONDS); }
    private boolean valid(WebSocketSession session) {
        return session.getPrincipal() instanceof org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken auth && SessionGuard.valid(auth.getToken());
    }
    @Override
    public void afterConnectionEstablished(
            WebSocketSession session) throws Exception {

        if (!valid(session)) { session.close(CloseStatus.POLICY_VIOLATION); return; }
        WebSocketSession safeSession =
            new ConcurrentWebSocketSessionDecorator(
                session,
                5000,
                65536
            );

        sessions.put(
            session.getId(),
            safeSession
        );

        try {
            safeSession.sendMessage(
                new TextMessage(
                    "{\"event\":\"CONNECTED\"}"
                )
            );

        } catch (IOException ex) {
            removeSession(session.getId());
            throw ex;
        }

        System.out.println(
            "WebSocket connected. Active clients: "
            + sessions.size()
        );
    }

    @Override
    public void afterConnectionClosed(
            WebSocketSession session,
            CloseStatus status) {

        sessions.remove(session.getId());

        System.out.println(
            "WebSocket disconnected. Active clients: "
            + sessions.size()
        );
    }

    @Override
    public void handleTransportError(
            WebSocketSession session,
            Throwable exception) {

        removeSession(session.getId());
    }

    public void broadcastUpdate(String event) {

        if (!event.equals("PATIENT_REGISTERED")
            && !event.equals("PATIENT_COMPLETED")) {

            throw new IllegalArgumentException(
                "Unsupported event."
            );
        }

        eventCount.incrementAndGet();

        if (broadcaster.isShutdown()) {
            return;
        }

        try {
            broadcaster.execute(() -> {

                TextMessage message =
                    new TextMessage(
                        "{\"event\":\"" + event + "\"}"
                    );

                sessions.forEach((id, session) -> {

                    if (!session.isOpen() || !valid(session)) {
                        removeSession(id);
                        return;
                    }

                    try {
                        session.sendMessage(message);

                    } catch (IOException |
                             RuntimeException ex) {

                        removeSession(id);
                    }
                });
            });

        } catch (
            java.util.concurrent.RejectedExecutionException ex
        ) {
            // Server is shutting down.
        }
    }

    private void removeSession(String id) {

        WebSocketSession session =
            sessions.remove(id);

        if (session != null && session.isOpen()) {
            try {
                session.close();
            } catch (IOException ignored) {
            }
        }
    }

    public int getConnectedClients() {
        return sessions.size();
    }

    public long getEventCount() {
        return eventCount.get();
    }

    @Override
    public void close() {

        guard.shutdownNow();
        broadcaster.shutdownNow();

        sessions.keySet().forEach(
            this::removeSession
        );
    }
}