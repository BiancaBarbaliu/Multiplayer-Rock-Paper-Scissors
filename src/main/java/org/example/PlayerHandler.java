package org.example;

import java.io.*;
import java.net.Socket;

public class PlayerHandler implements Runnable {
    private final Socket socket;
    private final Game game;
    private int id = -1;

    public PlayerHandler(Socket socket, Game game) {
        this.socket = socket;
        this.game = game;
    }

    @Override
    public void run() {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

            out.println("WELCOME: send JOIN your_name");
            String line;
            while ((line = in.readLine()) != null) {
                if (line.startsWith("JOIN ")) {
                    String name = line.substring(5).trim();
                    int assigned = game.join(name);
                    if (assigned == -1) {
                        out.println("ERROR: game full");
                    } else {
                        this.id = assigned;
                        out.println("JOINED " + assigned);
                    }
                } else if (line.startsWith("MOVE ")) {
                    if (id == -1) { out.println("ERROR: join first"); continue; }
                    String move = line.substring(5).trim();
                    String res = game.submitMove(id, move);
                    out.println(res);
                } else if (line.equals("STATUS")) {
                    if (id == -1) out.println("ERROR: join first"); else out.println(game.status(id));
                } else {
                    out.println("UNKNOWN_COMMAND");
                }
            }
        } catch (IOException e) {
        }
    }
}