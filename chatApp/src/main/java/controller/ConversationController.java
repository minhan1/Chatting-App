package controller;

import dao.ConversationDAO;
import entity.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@WebServlet("/conversation")
public class ConversationController extends HttpServlet {
    private ConversationDAO conversationDAO;

    @Override
    public void init() {
        conversationDAO = new ConversationDAO();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        doPost(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            resp.sendRedirect("login.jsp");
            return;
        }

        User currentUser = (User) session.getAttribute("user");
        String mode = req.getParameter("mode");
        if (mode == null) mode = "";

        try {
            switch (mode) {
                case "requestPrivate":
                case "request":
                    handlePrivateRequest(req, resp, currentUser);
                    break;

                case "respondPrivate":
                case "respond":
                    handlePrivateResponse(req, resp);
                    break;

                case "createGroup":
                    handleCreateGroup(req, resp, currentUser);
                    break;

                case "addMembers":
                    handleAddMembers(req, resp, currentUser);
                    break;

                case "kickUser":
                    handleKickUser(req, resp, currentUser);
                    break;

                case "leaveGroup":
                    handleLeaveGroup(req, resp, currentUser);
                    break;
                
                case "deletePrivateChat":
                    handleDeletePrivateChat(req, resp, currentUser);
                    break;

                case "deleteGroup":
                    handleDeleteGroup(req, resp, currentUser);
                    break;

                default:
                    resp.sendRedirect("users");
            }
        } catch (SQLException e) {
            throw new ServletException("Database error in ConversationController", e);
        }
    }

    private void handlePrivateRequest(HttpServletRequest req, HttpServletResponse resp, User currentUser) throws SQLException, IOException {
        int recipientId = Integer.parseInt(req.getParameter("recipientId"));
        conversationDAO.createPrivateChatRequest(currentUser.getUserId(), recipientId);
        resp.sendRedirect("users?request_sent=true");
    }

    private void handlePrivateResponse(HttpServletRequest req, HttpServletResponse resp) throws SQLException, IOException {
        int convoId = Integer.parseInt(req.getParameter("convoId"));
        String response = req.getParameter("response");

        if ("accept".equalsIgnoreCase(response)) {
            conversationDAO.updateConversationStatus(convoId, "ACTIVE");
            resp.sendRedirect("chat?mode=loadChat&convoId=" + convoId);
        } else {
            conversationDAO.updateConversationStatus(convoId, "DECLINED");
            resp.sendRedirect("home");
        }
    }

    private void handleCreateGroup(HttpServletRequest req, HttpServletResponse resp, User currentUser) throws SQLException, IOException {
        String groupName = req.getParameter("groupName");
        String[] memberIdsStr = req.getParameterValues("memberIds");

        List<Integer> memberIds = null;
        if (memberIdsStr != null) {
            memberIds = Arrays.stream(memberIdsStr)
                              .map(Integer::parseInt)
                              .collect(Collectors.toList());
        }

        if (groupName != null && !groupName.trim().isEmpty()) {
            conversationDAO.createGroupChat(groupName, currentUser.getUserId(), memberIds);
        }
        resp.sendRedirect("chat?mode=loadGlobalChat");
    }


    private void handleAddMembers(HttpServletRequest req, HttpServletResponse resp, User currentUser) throws SQLException, IOException {
        int convoId = Integer.parseInt(req.getParameter("convoId"));
        String currentUserRole = conversationDAO.getUserRoleInConversation(currentUser.getUserId(), convoId);

        if ("ADMIN".equalsIgnoreCase(currentUserRole)) {
            String[] userIdsToAddStr = req.getParameterValues("userIdsToAdd");
            if (userIdsToAddStr != null) {
                for (String userIdStr : userIdsToAddStr) {
                    int userIdToAdd = Integer.parseInt(userIdStr);
                    if (!conversationDAO.isUserParticipant(userIdToAdd, convoId)) {
                        conversationDAO.addParticipant(convoId, userIdToAdd, "MEMBER");
                    }
                }
            }
        }
        resp.sendRedirect("chat?mode=loadChat&convoId=" + convoId);
    }

    private void handleKickUser(HttpServletRequest req, HttpServletResponse resp, User currentUser) throws SQLException, IOException {
        int convoId = Integer.parseInt(req.getParameter("convoId"));
        int userToKickId = Integer.parseInt(req.getParameter("userId"));

        if (currentUser.getUserId() != userToKickId) { 
            String currentUserRole = conversationDAO.getUserRoleInConversation(currentUser.getUserId(), convoId);
            if ("ADMIN".equalsIgnoreCase(currentUserRole)) {
                conversationDAO.removeParticipant(convoId, userToKickId);
            }
        }
        resp.sendRedirect("chat?mode=loadChat&convoId=" + convoId);
    }


    private void handleLeaveGroup(HttpServletRequest req, HttpServletResponse resp, User currentUser) throws SQLException, IOException {
        int convoId = Integer.parseInt(req.getParameter("convoId"));

        if (conversationDAO.isUserParticipant(currentUser.getUserId(), convoId)) {
            conversationDAO.leaveGroup(convoId, currentUser.getUserId());
        }
        resp.sendRedirect("chat?mode=loadGlobalChat");
    }

    private void handleDeletePrivateChat(HttpServletRequest req, HttpServletResponse resp, User currentUser) throws SQLException, IOException {
        int convoId = Integer.parseInt(req.getParameter("convoId"));
    
        if (conversationDAO.isUserParticipant(currentUser.getUserId(), convoId)) {
            conversationDAO.deleteConversation(convoId);
        }
        resp.sendRedirect("chat?mode=loadGlobalChat");
    }
    
    private void handleDeleteGroup(HttpServletRequest req, HttpServletResponse resp, User currentUser) throws SQLException, IOException {
        int convoId = Integer.parseInt(req.getParameter("convoId"));
        String currentUserRole = conversationDAO.getUserRoleInConversation(currentUser.getUserId(), convoId);
    
        if ("ADMIN".equalsIgnoreCase(currentUserRole)) {
            conversationDAO.deleteConversation(convoId);
        }
        resp.sendRedirect("chat?mode=loadGlobalChat");
    }
}

