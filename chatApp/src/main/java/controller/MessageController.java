package controller;

import dao.ChatMessageDAO;
import dao.ConversationDAO;
import dao.UserDAO;
import entity.ChatMessage;
import entity.Conversation;
import entity.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

@WebServlet("/chat")
@MultipartConfig
public class MessageController extends HttpServlet {
    private static final int GLOBAL_CHAT_ID = 1;
    private static final int AI_BOT_USER_ID = 1;

    private ChatMessageDAO chatMessageDAO;
    private ConversationDAO conversationDAO;
    private UserDAO userDAO;

    @Override
    public void init() {
        chatMessageDAO = new ChatMessageDAO();
        conversationDAO = new ConversationDAO();
        userDAO = new UserDAO();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            resp.sendRedirect("login.jsp");
            return;
        }

        String mode = req.getParameter("mode");
        if (mode == null) mode = "loadGlobalChat";

        try {
        	switch (mode) {
            case "loadGlobalChat":
                loadChat(req, resp, GLOBAL_CHAT_ID);
                break;
            case "loadAiChat":
                handleAiChat(req, resp);
                break;
            case "loadChat":
                int convoId = Integer.parseInt(req.getParameter("convoId"));
                User currentUser = (User) session.getAttribute("user");
                
                // FIX: Add a check for GLOBAL_CHAT_ID to bypass the participant check
                if (convoId == GLOBAL_CHAT_ID || conversationDAO.isUserParticipant(currentUser.getUserId(), convoId)) {
                    loadChat(req, resp, convoId);
                } else {
                    resp.sendRedirect("home"); // This is what's causing your redirect
                }
                break;
            default:
                loadChat(req, resp, GLOBAL_CHAT_ID);
        }
        } catch (SQLException e) {
            throw new ServletException("Database error in MessageController", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String mode = req.getParameter("mode");
        if ("sendMessage".equals(mode)) {
            sendMessage(req, resp);
        } else {
            doGet(req, resp);
        }
    }

    private void sendMessage(HttpServletRequest req, HttpServletResponse resp) throws IOException, ServletException {
        try {
            User currentUser = (User) req.getSession().getAttribute("user");
            int convoId = Integer.parseInt(req.getParameter("conversationId"));
            String messageText = req.getParameter("messageText");

            ChatMessage msg = new ChatMessage();
            msg.setConversationId(convoId);
            msg.setSenderId(currentUser.getUserId());
            msg.setMessageText(messageText);
            msg.setTimestamp(Timestamp.from(Instant.now()));

            Part filePart = req.getPart("file");
            if (filePart != null && filePart.getSize() > 0) {
                String uploadPath = getServletContext().getRealPath("") + File.separator + "pFolder";
                File uploadDir = new File(uploadPath);
                if (!uploadDir.exists()) uploadDir.mkdirs();

                String fileName = System.currentTimeMillis() + "_" + filePart.getSubmittedFileName();
                filePart.write(uploadPath + File.separator + fileName);
                msg.setFilePath("pFolder/" + fileName);
            }

            chatMessageDAO.saveMessage(msg);

            resp.sendRedirect("chat?mode=loadChat&convoId=" + convoId);
        } catch (Exception e) {
            throw new ServletException("Error sending message", e);
        }
    }

    private void loadChat(HttpServletRequest req, HttpServletResponse resp, int conversationId) throws ServletException, IOException, SQLException {
        User currentUser = (User) req.getSession().getAttribute("user");
        Conversation currentConvo = conversationDAO.findConversationById(conversationId);
        if (currentConvo == null) {
            resp.sendRedirect("home");
            return;
        }

        if ("PRIVATE".equals(currentConvo.getConversationType())) {
            Integer otherUserId = (currentConvo.getUser1Id() == currentUser.getUserId()) ?
                    currentConvo.getUser2Id() : currentConvo.getUser1Id();
            if (otherUserId != null) currentConvo.setOtherUser(userDAO.findUserById(otherUserId));
        }

        if ("GROUP".equals(currentConvo.getConversationType())) {
            List<User> participants = conversationDAO.getParticipants(conversationId);
            currentConvo.setParticipants(participants);

            String currentUserRole = conversationDAO.getUserRoleInConversation(currentUser.getUserId(), conversationId);
            req.setAttribute("currentUserRole", currentUserRole);

            List<User> allUsers = userDAO.getAllChattableUsers();
            allUsers.removeAll(participants);
            req.setAttribute("nonParticipants", allUsers);
        }

        req.setAttribute("currentConversation", currentConvo);
        req.setAttribute("messages", chatMessageDAO.getMessagesByConversation(conversationId));
        req.setAttribute("sidebarConversations", conversationDAO.getConversationsForUser(currentUser.getUserId()));
        req.getRequestDispatcher("chat.jsp").forward(req, resp);
    }

    private void handleAiChat(HttpServletRequest req, HttpServletResponse resp) throws IOException, SQLException {
        User currentUser = (User) req.getSession().getAttribute("user");
        // Find an existing 1-to-1 conversation with the AI Bot
        Conversation aiConvo = conversationDAO.find1to1Conversation(currentUser.getUserId(), AI_BOT_USER_ID);

        // If no chat exists yet, create a new one
        if (aiConvo == null) {
            aiConvo = conversationDAO.createPrivateChatRequest(currentUser.getUserId(), AI_BOT_USER_ID);
            // Automatically accept the chat so the user can start talking
            conversationDAO.updateConversationStatus(aiConvo.getConversationId(), "ACCEPTED");
        }

        // Redirect the user to the chat screen
        resp.sendRedirect("chat?mode=loadChat&convoId=" + aiConvo.getConversationId());
    }
}