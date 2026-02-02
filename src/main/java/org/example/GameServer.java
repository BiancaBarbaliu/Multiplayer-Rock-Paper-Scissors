package org.example;

import java.io.IOException;
import java.net.BindException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;

public class GameServer {
    private final Game game = new Game();
    private final int tcpPort;
    private final int httpPort;

    public GameServer(int tcpPort, int httpPort) {
        this.tcpPort = tcpPort;
        this.httpPort = httpPort;
    }

    public void start() throws IOException {
        long pid = ProcessHandle.current().pid();
        System.out.println("Process PID=" + pid);

        WebServer web = new WebServer(httpPort, game);
        web.start();
        System.out.println("HTTP server running on http://localhost:" + httpPort);

        ServerSocket serverSocket = null;
        try {
            serverSocket = new ServerSocket();
            serverSocket.setReuseAddress(true);
            serverSocket.bind(new InetSocketAddress(tcpPort));
            System.out.println("TCP Server listening on " + tcpPort + " (PID=" + pid + ")");
        } catch (BindException be) {
            System.err.println("Failed to bind TCP port " + tcpPort + ": " + be.getMessage());
            System.err.println("PID=" + pid + " — run `lsof -iTCP:" + tcpPort + " -sTCP:LISTEN` or `jps -l` to find the process and stop it.");
            System.err.println("Attempting to bind to an ephemeral port instead...");
            // bind to ephemeral port
            serverSocket = new ServerSocket(0);
            System.out.println("TCP Server listening on ephemeral port " + serverSocket.getLocalPort() + " (PID=" + pid + ")");
        }

        try (ServerSocket ss = serverSocket) {
            while (true) {
                Socket client = ss.accept();
                new Thread(new PlayerHandler(client, game)).start();
            }
        }
    }

    public static void main(String[] args) throws Exception {
        new GameServer(5050, 8000).start();
    }
}