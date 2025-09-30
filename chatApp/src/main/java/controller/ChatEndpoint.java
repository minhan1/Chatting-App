package controller;

import com.google.gson.Gson;
import dao.ChatMessageDAO;
import dao.ConversationDAO;
import dao.UserDAO;
import entity.ChatMessage;
import entity.Conversation;
import jakarta.websocket.*;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import service.GeminiService;
import service.WebSocketService;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Date;

@ServerEndpoint("/chat/{conversationId}/{userId}")
public class ChatEndpoint {

    private static final int AI_BOT_USER_ID = 1;

    // Services & DAOs
    private static final WebSocketService webSocketService = new WebSocketService();
    private static final ChatMessageDAO chatMessageDAO = new ChatMessageDAO();
    private static final UserDAO userDAO = new UserDAO();
    private static final ConversationDAO conversationDAO = new ConversationDAO();
    private static final GeminiService geminiService = new GeminiService();
    private static final Gson gson = new Gson();

    @OnOpen
    public void onOpen(Session session,
                       @PathParam("conversationId") int conversationId,
                       @PathParam("userId") int userId) throws IOException {
        System.out.println("🔗 WebSocket opened for user " + userId + " in conversation " + conversationId);

        if (conversationDAO.isUserParticipant(userId, conversationId)) {
            webSocketService.joinRoom(conversationId, userId, session);
        } else {
            System.out.println("❌ Unauthorized WebSocket attempt by user " + userId + " for conversation " + conversationId);
            session.close();
        }
    }

    @OnMessage
    public void onMessage(String messageJson,
                          Session session,
                          @PathParam("conversationId") int conversationId) throws IOException {
        try {
            System.out.println("📩 Received message: " + messageJson);

            // Parse JSON into ChatMessage
            ChatMessage userMessage = gson.fromJson(messageJson, ChatMessage.class);
            userMessage.setTimestamp(Timestamp.from(Instant.now()));

            // Set sender username
            userMessage.setSenderUsername(userDAO.findUserById(userMessage.getSenderId()).getUsername());

            // Save message to DB
            chatMessageDAO.sendMessage(userMessage);

            // Broadcast to participants
            userMessage.setMessageType("NEW_MESSAGE");
            webSocketService.broadcastMessage(conversationId, userMessage);

            // Check for AI conversation
            Conversation convo = conversationDAO.findConversationById(conversationId);
            boolean isAiChat = convo != null &&
                               "PRIVATE".equals(convo.getConversationType()) &&
                               (convo.getUser1Id() == AI_BOT_USER_ID || convo.getUser2Id() == AI_BOT_USER_ID);

            if (isAiChat && userMessage.getSenderId() != AI_BOT_USER_ID) {
                String aiResponseText = geminiService.generateResponse(userMessage.getMessageText());

                ChatMessage aiMessage = new ChatMessage();
                aiMessage.setConversationId(conversationId);
                aiMessage.setSenderId(AI_BOT_USER_ID);
                aiMessage.setSenderUsername("Gemini AI");
                aiMessage.setMessageText(aiResponseText);
                aiMessage.setTimestamp(new Date());
                aiMessage.setMessageType("NEW_MESSAGE");

                chatMessageDAO.sendMessage(aiMessage);
                webSocketService.broadcastMessage(conversationId, aiMessage);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            session.getBasicRemote().sendText(gson.toJson("❌ Database error while processing message."));
        } catch (Exception e) {
            e.printStackTrace();
            session.getBasicRemote().sendText(gson.toJson("❌ Error processing message."));
        }
    }

    @OnClose
    public void onClose(Session session,
                        @PathParam("conversationId") int conversationId,
                        @PathParam("userId") int userId) {
        webSocketService.leaveRoom(conversationId, userId);
        System.out.println("🔒 WebSocket closed for user " + userId + " in conversation " + conversationId);
    }

    @OnError
    public void onError(Session session, Throwable throwable) {
        System.err.println("⚠️ WebSocket Error: " + throwable.getMessage());
        throwable.printStackTrace();
    }
}
