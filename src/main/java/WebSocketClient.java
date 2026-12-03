
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;

import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import tools.jackson.databind.ObjectMapper;

public class WebSocketClient implements AutoCloseable {

    private final String serverUrl = System.getProperty(
            "smarter.ws.url",
            "ws://127.0.0.1:8080/ws/patients"
    );

    private final HttpClient httpClient =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(5))
                    .build();

    private final ObjectMapper mapper = new ObjectMapper();

    private final ScheduledExecutorService scheduler =
            Executors.newSingleThreadScheduledExecutor(r -> {

                Thread thread = new Thread(
                        r, "SmartER-WebSocket"
                );

                thread.setDaemon(true);

                return thread;
            });

    private final Runnable onUpdate;
    private final Consumer<String> onStatus;

    private volatile WebSocket socket;

    private volatile boolean connected = false;
    private volatile boolean connecting = false;
    private volatile boolean closed = false;

    private boolean started = false;

    private volatile String connectionToken;

    public record ServerEvent(String event) {}

    public WebSocketClient(
            Runnable onUpdate,
            Consumer<String> onStatus
    ) {

        this.onUpdate = onUpdate;
        this.onStatus = onStatus;
    }

    // ================= START =================

    public synchronized void start() {

        if (started || closed) {
            return;
        }

        started = true;

        scheduler.scheduleWithFixedDelay(
                this::maintainConnection,
                0,
                3,
                TimeUnit.SECONDS
        );
    }

    // ================= SESSION CONTROL =================

    private void maintainConnection() {

        if (closed) {
            return;
        }

        try {

            String token = SessionManager.getToken();

            if (token == null) {

                disconnect();

                onStatus.accept("SESSION EXPIRED");

                return;
            }

            if (connectionToken != null
                    && !connectionToken.equals(token)) {

                disconnect();
            }

            connect();

        } catch (RuntimeException e) {

            if (!closed) {
                onStatus.accept("RECONNECTING...");
            }
        }
    }

    // ================= CONNECT =================

    private synchronized void connect() {

        if (closed || connected || connecting) {
            return;
        }

        String token = SessionManager.getToken();

        if (token == null) {

            onStatus.accept("SESSION EXPIRED");

            return;
        }

        connecting = true;
        connectionToken = token;

        onStatus.accept("CONNECTING...");

        httpClient.newWebSocketBuilder()

                .connectTimeout(Duration.ofSeconds(5))

                .header(
                        "Authorization",
                        "Bearer " + token
                )

                .buildAsync(
                        URI.create(serverUrl),
                        new SocketListener(token)
                )

                .whenComplete((webSocket, error) -> {

                    synchronized (WebSocketClient.this) {

                        connecting = false;

                        if (closed
                                || !token.equals(
                                        SessionManager.getToken()
                                )) {

                            if (webSocket != null) {
                                webSocket.abort();
                            }

                            return;
                        }

                        if (error != null) {

                            connected = false;
                            socket = null;

                            onStatus.accept("RECONNECTING...");
                        }
                    }
                });
    }

    // ================= LISTENER =================

    private class SocketListener
            implements WebSocket.Listener {

        private final String token;

        private final StringBuilder message =
                new StringBuilder();

        private SocketListener(String token) {
            this.token = token;
        }

        @Override
        public void onOpen(WebSocket webSocket) {

            synchronized (WebSocketClient.this) {

                if (closed
                        || !token.equals(
                                SessionManager.getToken()
                        )) {

                    webSocket.abort();

                    return;
                }

                socket = webSocket;
                connected = true;
                connecting = false;
            }

            onStatus.accept("LIVE");

            webSocket.request(1);
        }

        @Override
        public CompletionStage<?> onText(
                WebSocket webSocket,
                CharSequence data,
                boolean last
        ) {

            if (closed
                    || !token.equals(
                            SessionManager.getToken()
                    )) {

                webSocket.abort();

                return null;
            }

            if (message.length() + data.length() > 4096) {

                message.setLength(0);

                webSocket.abort();

                markDisconnected(webSocket);

                return null;
            }

            message.append(data);

            if (last) {

                String json = message.toString();

                message.setLength(0);

                try {

                    ServerEvent event = mapper.readValue(
                            json,
                            ServerEvent.class
                    );

                    if (event != null
                            && event.event() != null) {

                        switch (event.event()) {

                            case "CONNECTED":
                            case "PATIENT_REGISTERED":
                            case "PATIENT_COMPLETED":

                                onUpdate.run();

                                break;

                            default:
                                break;
                        }
                    }

                } catch (Exception ignored) {

                    // Ignore invalid server events.
                }
            }

            webSocket.request(1);

            return null;
        }

        @Override
        public CompletionStage<?> onClose(
                WebSocket webSocket,
                int statusCode,
                String reason
        ) {

            markDisconnected(webSocket);

            return null;
        }

        @Override
        public void onError(
                WebSocket webSocket,
                Throwable error
        ) {

            webSocket.abort();

            markDisconnected(webSocket);
        }
    }

    // ================= DISCONNECTION =================

    private synchronized void markDisconnected(
            WebSocket webSocket
    ) {

        if (socket != webSocket) {
            return;
        }

        socket = null;
        connected = false;
        connecting = false;

        if (!closed) {

            onStatus.accept(
                    SessionManager.isLoggedIn()
                            ? "RECONNECTING..."
                            : "SESSION EXPIRED"
            );
        }
    }

    private synchronized void disconnect() {

        WebSocket current = socket;

        socket = null;
        connected = false;
        connectionToken = null;

        if (current != null) {

            current.sendClose(
                    WebSocket.NORMAL_CLOSURE,
                    "Session ended"
            ).orTimeout(
                    2, TimeUnit.SECONDS
            ).exceptionally(error -> {

                current.abort();

                return null;
            });
        }
    }

    // ================= STATUS =================

    public boolean isConnected() {

        return connected
                && !closed
                && SessionManager.isLoggedIn();
    }

    public boolean isConnecting() {
        return connecting;
    }

    // ================= SHUTDOWN =================

    @Override
    public synchronized void close() {

        if (closed) {
            return;
        }

        closed = true;

        scheduler.shutdownNow();

        disconnect();
    }
}
