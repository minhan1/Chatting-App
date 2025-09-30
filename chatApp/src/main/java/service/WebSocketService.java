package service;

import entity.ChatMessage;
import com.google.gson.Gson;
import jakarta.websocket.Session;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class WebSocketService {

    private final Map<Integer, Map<Integer, Session>> rooms = new ConcurrentHashMap<>();
    private final Gson gson = new Gson();

    public void joinRoom(int conversationId, int userId, Session session) {
        rooms.computeIfAbsent(conversationId, k -> new ConcurrentHashMap<>())
             .put(userId, session);
    }

    public void leaveRoom(int conversationId, int userId) {
        Map<Integer, Session> room = rooms.get(conversationId);
        if (room != null) {
            room.remove(userId);
            if (room.isEmpty()) {
                rooms.remove(conversationId);
            }
        }
    }

    public void broadcastMessage(int conversationId, ChatMessage message) throws IOException {
        Map<Integer, Session> room = rooms.get(conversationId);
        if (room != null) {
            for (Session session : room.values()) {
                if (session.isOpen()) {
                    session.getBasicRemote().sendText(gson.toJson(message));
                }
            }
        }
    }
}
