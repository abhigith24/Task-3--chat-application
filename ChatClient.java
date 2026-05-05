/**
 * ============================================================
 * CodTech Internship - Task 3: Multithreaded Chat Application
 * FILE: ChatClient.java
 * ============================================================
 * Description : A TCP chat client that connects to ChatServer,
 *               sends messages typed by the user, and displays
 *               messages from other participants in real time.
 *               Two threads run concurrently:
 *                 • ReadThread  – listens for incoming messages
 *                 • Main thread – reads user keyboard input
 *
 * Run: java ChatClient          (connects to localhost:5000)
 *      java ChatClient 192.168.x.x  (custom server IP)
 * ============================================================
 */

import java.io.*;
import java.net.*;
import java.util.Scanner;

public class ChatClient {

    private static final int    DEFAULT_PORT = 5000;
    private static final String DEFAULT_HOST = "localhost";

    // ── Main ─────────────────────────────────────────────────
    public static void main(String[] args) throws IOException {

        // Allow passing server IP as command-line argument
        String host = (args.length > 0) ? args[0] : DEFAULT_HOST;

        System.out.println("╔══════════════════════════════════════╗");
        System.out.println("║   CodTech Chat Client                ║");
        System.out.println("╚══════════════════════════════════════╝");
        System.out.println("Connecting to " + host + ":" + DEFAULT_PORT + " ...");

        try (
            Socket socket = new Socket(host, DEFAULT_PORT);
            PrintWriter  out = new PrintWriter(socket.getOutputStream(), true);
            BufferedReader in  = new BufferedReader(
                    new InputStreamReader(socket.getInputStream()));
            Scanner keyboard = new Scanner(System.in)
        ) {
            System.out.println("Connected! Type /quit to exit.\n");

            // ── Thread 1: Receive messages from server ──────
            // Runs as a daemon so it exits when the main thread exits
            Thread readThread = new Thread(new ReadThread(in));
            readThread.setDaemon(true);
            readThread.start();

            // ── Thread 2 (main): Send messages to server ────
            while (keyboard.hasNextLine()) {
                String userInput = keyboard.nextLine();
                out.println(userInput);           // send to server

                if (userInput.equalsIgnoreCase("/quit")) {
                    System.out.println("Disconnecting...");
                    break;
                }
            }
        } catch (ConnectException e) {
            System.err.println("[ERROR] Could not connect to server. Is ChatServer running?");
        }
    }

    // ══════════════════════════════════════════════════════════
    //  Inner Runnable: continuously reads messages from server
    // ══════════════════════════════════════════════════════════
    static class ReadThread implements Runnable {

        private final BufferedReader in;

        ReadThread(BufferedReader in) {
            this.in = in;
        }

        @Override
        public void run() {
            try {
                String serverMessage;
                // Keep printing every line received from the server
                while ((serverMessage = in.readLine()) != null) {
                    System.out.println(serverMessage);
                }
            } catch (IOException e) {
                System.out.println("[DISCONNECTED] Server closed the connection.");
            }
        }
    }
}
