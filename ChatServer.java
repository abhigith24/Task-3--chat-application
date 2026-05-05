/**
 * ============================================================
 * CodTech Internship - Task 3: Multithreaded Chat Application
 * FILE: ChatServer.java
 * ============================================================
 * Description : A TCP chat server that accepts multiple client
 *               connections, each handled in its own thread.
 *               Messages from any client are broadcast to ALL
 *               connected clients in real time.
 *
 * How to run:
 *   1. Compile:  javac ChatServer.java ChatClient.java
 *   2. Start server in one terminal:
 *        java ChatServer
 *   3. Start clients in separate terminals:
 *        java ChatClient
 *   (Repeat step 3 for as many clients as you like)
 * ============================================================
 */

import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;

public class ChatServer {

    // Port the server listens on
    private static final int PORT = 5000;

    // Thread-safe set of all currently connected client writers
    // Using CopyOnWriteArrayList to avoid ConcurrentModificationException
    private static final List<PrintWriter> clientWriters =
            new CopyOnWriteArrayList<>();

    // Formatter for log timestamps
    private static final SimpleDateFormat SDF =
            new SimpleDateFormat("HH:mm:ss");

    // ── Main ─────────────────────────────────────────────────
    public static void main(String[] args) throws IOException {
        System.out.println("╔══════════════════════════════════════╗");
        System.out.println("║   CodTech Chat Server  (port " + PORT + ")  ║");
        System.out.println("╚══════════════════════════════════════╝");
        System.out.println("[" + now() + "] Server started. Waiting for clients...\n");

        // Create a fixed thread pool to handle up to 20 concurrent clients
        ExecutorService pool = Executors.newFixedThreadPool(20);

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                // Block until a client connects, then hand it to a thread
                Socket clientSocket = serverSocket.accept();
                System.out.println("[" + now() + "] New client connected: "
                        + clientSocket.getRemoteSocketAddress());
                pool.execute(new ClientHandler(clientSocket));
            }
        }
    }

    /**
     * Broadcasts a message to every connected client.
     *
     * @param message the text to send to all clients
     */
    static void broadcast(String message) {
        System.out.println("[" + now() + "] BROADCAST: " + message);
        for (PrintWriter writer : clientWriters) {
            writer.println(message);   // println flushes because auto-flush = true
        }
    }

    /** @return current time as HH:mm:ss */
    private static String now() {
        return SDF.format(new Date());
    }

    // ══════════════════════════════════════════════════════════
    //  Inner class: handles one connected client on its own thread
    // ══════════════════════════════════════════════════════════
    static class ClientHandler implements Runnable {

        private final Socket socket;
        private PrintWriter  out;
        private String       clientName = "Unknown";

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try (
                BufferedReader in = new BufferedReader(
                        new InputStreamReader(socket.getInputStream()));
                PrintWriter out = new PrintWriter(
                        socket.getOutputStream(), true)  // auto-flush = true
            ) {
                this.out = out;

                // 1. Ask the client for their display name
                out.println("Enter your name: ");
                clientName = in.readLine();
                if (clientName == null || clientName.isBlank()) {
                    clientName = "Client-" + socket.getPort();
                }

                // 2. Register this client's writer so it receives broadcasts
                clientWriters.add(out);

                // 3. Announce arrival to everyone
                broadcast("*** " + clientName + " has joined the chat! ***");

                // 4. Listen for messages and broadcast each one
                String message;
                while ((message = in.readLine()) != null) {
                    if (message.equalsIgnoreCase("/quit")) {
                        break;   // Client typed /quit — exit loop
                    }
                    // Format: [HH:mm:ss] Name: message
                    broadcast("[" + now() + "] " + clientName + ": " + message);
                }

            } catch (IOException e) {
                System.out.println("[" + now() + "] Connection lost: " + clientName);
            } finally {
                // 5. Remove writer on disconnect and announce departure
                if (out != null) clientWriters.remove(out);
                broadcast("*** " + clientName + " has left the chat. ***");
                try { socket.close(); } catch (IOException ignored) { }
            }
        }
    }
}
