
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

    private final String serverUrl =
        System.getProperty(
            "smarter.ws.url",
            "ws://127.0.0.1:8080/ws/patients"
        );

    private final HttpClient client =
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private final ObjectMapper mapper =
        new ObjectMapper();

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

    public record ServerEvent(String event) {}

    public WebSocketClient(
        Runnable onUpdate,
        Consumer<String> onStatus
    ) {
        this.onUpdate = onUpdate;
        this.onStatus = onStatus;
    }

    public synchronized void start() {

        if (started || closed) {
            return;
        }

        started = true;

        scheduler.scheduleWithFixedDelay(
            this::connect,
            0,
            3,
            TimeUnit.SECONDS
        );
    }

    private synchronized void connect() {

        if (closed || connected || connecting) {
            return;
        }

        connecting = true;

        onStatus.accept("CONNECTING");

        try {

            client.newWebSocketBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .buildAsync(
                    URI.create(serverUrl),
                    new Listener()
                )
                .whenComplete((ws, error) -> {

                    synchronized (this) {

                        connecting = false;

                        if (error != null && !closed) {

                            connected = false;

                            onStatus.accept(
                                "RECONNECTING"
                            );
                        }
                    }
                });

        } catch (RuntimeException ex) {

            connecting = false;
            connected = false;

            onStatus.accept("RECONNECTING");
        }
    }

    private class Listener
            implements WebSocket.Listener {

        private final StringBuilder buffer =
            new StringBuilder();

        @Override
        public void onOpen(WebSocket webSocket) {

            synchronized (WebSocketClient.this) {

                if (closed) {

                    webSocket.abort();
                    return;
                }

                socket = webSocket;

                connected = true;

                onStatus.accept("LIVE");

                webSocket.request(1);
            }
        }

        @Override
        public CompletionStage<?> onText(
            WebSocket webSocket,
            CharSequence data,
            boolean last
        ) {

            if (closed || socket != webSocket) {
                return null;
            }

            buffer.append(data);

            if (buffer.length() > 4096) {

                buffer.setLength(0);

                webSocket.abort();

                disconnected(webSocket);

                return null;
            }

            if (last) {

                String message = buffer.toString();

                buffer.setLength(0);

                try {

                    ServerEvent event =
                        mapper.readValue(
                            message,
                            ServerEvent.class
                        );

                    switch (event.event()) {

                        case "CONNECTED":
                        case "PATIENT_REGISTERED":
                        case "PATIENT_COMPLETED":

                            onUpdate.run();
                            break;

                        default:
                            break;
                    }

                } catch (RuntimeException ex) {

                    System.err.println(
                        "Invalid WebSocket event: "
                        + ex.getMessage()
                    );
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

            disconnected(webSocket);

            return null;
        }

        @Override
        public void onError(
            WebSocket webSocket,
            Throwable error
        ) {

            disconnected(webSocket);
        }
    }

    private synchronized void disconnected(
        WebSocket webSocket
    ) {

        if (socket != webSocket) {
            return;
        }

        connected = false;

        socket = null;

        if (!closed) {

            onStatus.accept("RECONNECTING");
        }
    }

    public boolean isConnected() {
        return connected;
    }

    @Override
    public synchronized void close() {

        if (closed) {
            return;
        }

        closed = true;

        connected = false;

        scheduler.shutdownNow();

        WebSocket current = socket;

        socket = null;

        if (current != null) {

            current.sendClose(
                WebSocket.NORMAL_CLOSURE,
                "Dashboard closed"
            ).orTimeout(
                2, TimeUnit.SECONDS
            ).exceptionally(error -> {

                current.abort();

                return null;
            });
        }
    }
}
