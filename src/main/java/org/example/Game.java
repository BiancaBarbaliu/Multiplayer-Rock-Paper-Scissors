package org.example;

import java.util.HashMap;
import java.util.Map;

public class Game {
    private final Map<Integer, String> names = new HashMap<>();
    private final Map<Integer, String> moves = new HashMap<>();
    private final Map<Integer, Integer> scores = new HashMap<>();
    private String lastResult = null;

    public synchronized int join(String name) {
        if (!names.containsKey(1)) {
            names.put(1, name);
            scores.putIfAbsent(1, 0);
            return 1;
        } else if (!names.containsKey(2)) {
            names.put(2, name);
            scores.putIfAbsent(2, 0);
            return 2;
        } else {
            return -1;
        }
    }

    public synchronized String submitMove(int playerId, String move) {
        if (!names.containsKey(playerId)) return "ERROR: not joined";
        move = move.toLowerCase();
        if (!move.equals("rock") && !move.equals("paper") && !move.equals("scissors")) return "ERROR: invalid move";
        moves.put(playerId, move);
        if (moves.size() == 2) {
            String r = resolveRound();
            lastResult = r;
            moves.clear();
            return r;
        } else {
            return "WAITING_FOR_OPPONENT";
        }
    }

    public synchronized String getPlayers() {
        StringBuilder sb = new StringBuilder("PLAYERS\n");
        for (Map.Entry<Integer, String> entry : names.entrySet()) {
            sb.append(entry.getKey()).append("=").append(entry.getValue()).append("\n");
        }
        return sb.toString();
    }

    public synchronized String getScores() {
        StringBuilder sb = new StringBuilder("SCORES\n");
        for (Map.Entry<Integer, Integer> entry : scores.entrySet()) {
            sb.append(entry.getKey()).append("=").append(entry.getValue()).append("\n");
        }
        return sb.toString();
    }

    public synchronized String getScoresWithNames() {
        StringBuilder sb = new StringBuilder("SCORES\n");
        for (Map.Entry<Integer, String> entry : names.entrySet()) {
            int playerId = entry.getKey();
            String playerName = entry.getValue();
            int playerScore = scores.getOrDefault(playerId, 0);
            sb.append(playerName).append("=").append(playerScore).append("\n");
        }
        return sb.toString();
    }

    public synchronized String getMove(int id) {
        if (lastResult != null) {
            return lastResult;
        }
        return "YOUR_MOVE=" + moves.getOrDefault(id, "none");
    }

    public synchronized void clearLastResult() {
        lastResult = null;
    }

    public synchronized void resetGame() {
        names.clear();
        moves.clear();
        scores.clear();
        lastResult = null;
    }

    private String resolveRound() {
        String a = moves.get(1);
        String b = moves.get(2);

        System.out.println("DEBUG: Player 1 move: " + a + ", Player 2 move: " + b);

        String resultType;
        if (a.equals(b)) {
            resultType = "DRAW";
            System.out.println("DEBUG: Result is DRAW");
        } else if (beats(a, b)) {
            resultType = names.get(1) + " (1) wins";
            scores.put(1, scores.getOrDefault(1,0) + 1);
            System.out.println("DEBUG: Player 1 wins - " + a + " beats " + b);
        } else {
            resultType = names.get(2) + " (2) wins";
            scores.put(2, scores.getOrDefault(2,0) + 1);
            System.out.println("DEBUG: Player 2 wins - " + b + " beats " + a);
        }

        String result = "RESULT=" + resultType + "\nplayer1=" + a + "\nplayer2=" + b +
               "\nSCORES\n" + names.get(1) + "=" + scores.get(1) + "\n" + names.get(2) + "=" + scores.get(2);

        System.out.println("DEBUG: Full result:\n" + result);

        return result;
    }

    private boolean beats(String x, String y) {
        System.out.println("DEBUG beats(): x=" + x + ", y=" + y);
        boolean result = (x.equals("rock") && y.equals("scissors")) ||
               (x.equals("paper") && y.equals("rock")) ||
               (x.equals("scissors") && y.equals("paper"));
        System.out.println("DEBUG beats() result: " + result);
        return result;
    }

    public synchronized String status(int playerId) {
        StringBuilder sb = new StringBuilder();
        sb.append("PLAYERS\n");
        sb.append("1=").append(names.getOrDefault(1, "empty")).append("\n");
        sb.append("2=").append(names.getOrDefault(2, "empty")).append("\n");
        sb.append("SCORES\n");
        sb.append("1=").append(scores.getOrDefault(1,0)).append("\n");
        sb.append("2=").append(scores.getOrDefault(2,0)).append("\n");
        if (moves.containsKey(playerId)) sb.append("YOUR_MOVE=").append(moves.get(playerId)).append("\n");
        return sb.toString();
    }
}