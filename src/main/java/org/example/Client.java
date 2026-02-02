
package org.example;

import java.io.*;
import java.net.Socket;
import java.util.Scanner;

public class Client {
    public static void main(String[] args) throws Exception {
        String host = "localhost";
        int port = 5000;
        try (Socket socket = new Socket(host, port);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             Scanner sc = new Scanner(System.in)) {

            // reader thread
            new Thread(() -> {
                try {
                    String s;
                    while ((s = in.readLine()) != null) {
                        System.out.println("[SERVER] " + s);
                    }
                } catch (IOException ignored) {}
            }).start();

            System.out.println("Enter commands: JOIN name | MOVE rock|paper|scissors | STATUS | QUIT");
            while (sc.hasNextLine()) {
                String cmd = sc.nextLine();
                if (cmd.equalsIgnoreCase("QUIT")) break;
                out.println(cmd);
            }
        }
    }
}