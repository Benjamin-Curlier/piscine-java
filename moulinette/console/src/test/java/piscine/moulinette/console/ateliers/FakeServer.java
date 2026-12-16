package piscine.moulinette.console.ateliers;

import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.SocketTimeoutException;

/** Remplace l’application Spring dans un JAR de test : écoute le port reçu, puis s’arrête seule. */
public final class FakeServer {
    private FakeServer() {}

    public static void main(String[] args) throws Exception {
        int port = 0;
        for (String arg : args) {
            if (arg.startsWith("--server.port=")) port = Integer.parseInt(arg.substring("--server.port=".length()));
        }
        long end = System.currentTimeMillis() + 120_000;
        if (port == 0) {
            Thread.sleep(Math.max(0, end - System.currentTimeMillis()));
            return;
        }
        try (var socket = new ServerSocket()) {
            socket.bind(new InetSocketAddress("127.0.0.1", port));
            socket.setSoTimeout(500);
            while (System.currentTimeMillis() < end) {
                try (var client = socket.accept()) {
                    client.getOutputStream().write("HTTP/1.0 200 OK\r\n\r\n".getBytes());
                } catch (SocketTimeoutException waiting) {
                    // Nouvelle vérification de l’échéance.
                }
            }
        }
    }
}
