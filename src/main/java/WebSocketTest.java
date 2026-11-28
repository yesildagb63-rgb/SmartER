import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;

import java.util.concurrent.CompletionStage;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class WebSocketTest {

    public static void main(String[] args)
            throws Exception {

        CountDownLatch connected =
            new CountDownLatch(1);

        CountDownLatch registered =
            new CountDownLatch(1);

        CountDownLatch completed =
            new CountDownLatch(1);

        WebSocket socket =
            HttpClient.newHttpClient()
                .newWebSocketBuilder()
                .buildAsync(
                    URI.create(
                        "ws://127.0.0.1:8080/ws/patients"
                    ),
                    new WebSocket.Listener() {

                        private final StringBuilder buffer =
                            new StringBuilder();

                        @Override
                        public void onOpen(
                                WebSocket webSocket) {

                            System.out.println(
                                "WebSocket connection opened."
                            );

                            webSocket.request(1);
                        }

                        @Override
                        public CompletionStage<?> onText(
                                WebSocket webSocket,
                                CharSequence data,
                                boolean last) {

                            buffer.append(data);

                            if (last) {

                                String message =
                                    buffer.toString();

                                buffer.setLength(0);

                                System.out.println(
                                    "EVENT: " + message
                                );

                                if (message.contains(
                                        "\"CONNECTED\"")) {

                                    connected.countDown();
                                }

                                if (message.contains(
                                        "\"PATIENT_REGISTERED\"")) {

                                    registered.countDown();
                                }

                                if (message.contains(
                                        "\"PATIENT_COMPLETED\"")) {

                                    completed.countDown();
                                }
                            }

                            webSocket.request(1);

                            return null;
                        }

                        @Override
                        public void onError(
                                WebSocket webSocket,
                                Throwable error) {

                            error.printStackTrace();
                        }
                    }
                ).get(10, TimeUnit.SECONDS);

        try {

            if (!connected.await(
                    10, TimeUnit.SECONDS)) {

                throw new IllegalStateException(
                    "Connection event not received."
                );
            }

            ApiClient api = new ApiClient();

            Patient patient = api.registerPatient(
                "WebSocket Demo Patient",
                35,
                1
            );

            System.out.println(
                "Registered patient ID: "
                + patient.getId()
            );

            if (!registered.await(
                    10, TimeUnit.SECONDS)) {

                throw new IllegalStateException(
                    "Registration event not received."
                );
            }

            Patient treated =
                api.treatNextPatient();

            if (treated == null) {

                throw new IllegalStateException(
                    "No patient treated."
                );
            }

            System.out.println(
                "Completed patient ID: "
                + treated.getId()
            );

            if (!completed.await(
                    10, TimeUnit.SECONDS)) {

                throw new IllegalStateException(
                    "Completion event not received."
                );
            }

            System.out.println(
                "WEBSOCKET TEST: PASS"
            );

        } finally {

            socket.sendClose(
                WebSocket.NORMAL_CLOSURE,
                "Test completed"
            ).get(5, TimeUnit.SECONDS);
        }
    }
}