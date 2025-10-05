package dao;

import entity.Conversation;
import entity.User;
import databasesetup.DBConnection;

import java.sql.*;
import java.util.*;

public class ConversationDAO {


    public void addParticipant(int convoId, int userId, String role) throws SQLException {
        String sql = "INSERT INTO conversation_participants (conversationId, userId, role) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, convoId);
            pstmt.setInt(2, userId);
            pstmt.setString(3, role);
            pstmt.executeUpdate();
        }
    }

    private void addParticipant(int convoId, int userId, String role, Connection conn) throws SQLException {
        String sql = "INSERT INTO conversation_participants (conversationId, userId, role) VALUES (?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, convoId);
            pstmt.setInt(2, userId);
            pstmt.setString(3, role);
            pstmt.executeUpdate();
        }
    }

    public boolean removeParticipant(int conversationId, int userId) throws SQLException {
        String sql = "DELETE FROM conversation_participants WHERE conversationId = ? AND userId = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, conversationId);
            pstmt.setInt(2, userId);
            return pstmt.executeUpdate() > 0;
        }
    }

    public void leaveGroup(int conversationId, int userId) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String currentUserRole = getUserRoleInConversation(userId, conversationId, conn);
                if ("ADMIN".equalsIgnoreCase(currentUserRole)) {
                    if (isLastAdmin(conversationId, conn)) {
                        promoteNextAdmin(conversationId, userId, conn);
                    }
                }

                String deleteSql = "DELETE FROM conversation_participants WHERE conversationId = ? AND userId = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(deleteSql)) {
                    pstmt.setInt(1, conversationId);
                    pstmt.setInt(2, userId);
                    pstmt.executeUpdate();
                }

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    private boolean isLastAdmin(int conversationId, Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM conversation_participants WHERE conversationId = ? AND role = 'ADMIN'";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, conversationId);
            ResultSet rs = pstmt.executeQuery();
            return rs.next() && rs.getInt(1) <= 1;
        }
    }

    private void promoteNextAdmin(int conversationId, int currentAdminId, Connection conn) throws SQLException {
        String findSql = "SELECT userId FROM conversation_participants " +
                         "WHERE conversationId = ? AND userId != ? ORDER BY joinedAt ASC LIMIT 1";
        int nextAdminId = -1;
        try (PreparedStatement findPstmt = conn.prepareStatement(findSql)) {
            findPstmt.setInt(1, conversationId);
            findPstmt.setInt(2, currentAdminId);
            ResultSet rs = findPstmt.executeQuery();
            if (rs.next()) {
                nextAdminId = rs.getInt("userId");
            }
        }

        if (nextAdminId != -1) {
            String updateSql = "UPDATE conversation_participants SET role = 'ADMIN' WHERE conversationId = ? AND userId = ?";
            try (PreparedStatement updatePstmt = conn.prepareStatement(updateSql)) {
                updatePstmt.setInt(1, conversationId);
                updatePstmt.setInt(2, nextAdminId);
                updatePstmt.executeUpdate();
            }
        }
    }


    public Conversation createGroupChat(String groupName, int creatorId, List<Integer> memberIds) throws SQLException {
        String convoSql = "INSERT INTO conversations (conversationType, conversationName, createdBy, status) " +
                          "VALUES ('GROUP', ?, ?, 'ACTIVE')";
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement pstmt = conn.prepareStatement(convoSql, Statement.RETURN_GENERATED_KEYS)) {
                pstmt.setString(1, groupName);
                pstmt.setInt(2, creatorId);
                pstmt.executeUpdate();

                ResultSet rs = pstmt.getGeneratedKeys();
                if (rs.next()) {
                    int convoId = rs.getInt(1);
                    addParticipant(convoId, creatorId, "ADMIN", conn);
                    if (memberIds != null) {
                        for (Integer memberId : memberIds) {
                            if (memberId != creatorId) {
                                addParticipant(convoId, memberId, "MEMBER", conn);
                            }
                        }
                    }
                    conn.commit();
                    return findConversationById(convoId);
                } else {
                    conn.rollback();
                    throw new SQLException("Creating group chat failed, no ID obtained.");
                }
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }


    public Conversation createPrivateChatRequest(int requesterId, int recipientId) throws SQLException {
        Conversation existingConvo = find1to1Conversation(requesterId, recipientId);
        if (existingConvo != null) return existingConvo;

        String convoSql = "INSERT INTO conversations (conversationType, user1Id, user2Id, createdBy, status) " +
                          "VALUES ('PRIVATE', ?, ?, ?, 'PENDING')";
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement pstmt = conn.prepareStatement(convoSql, Statement.RETURN_GENERATED_KEYS)) {
                pstmt.setInt(1, Math.min(requesterId, recipientId));
                pstmt.setInt(2, Math.max(requesterId, recipientId));
                pstmt.setInt(3, requesterId);
                pstmt.executeUpdate();

                ResultSet rs = pstmt.getGeneratedKeys();
                if (rs.next()) {
                    int convoId = rs.getInt(1);
                    addParticipant(convoId, requesterId, "MEMBER", conn);
                    addParticipant(convoId, recipientId, "MEMBER", conn);
                    conn.commit();
                    return findConversationById(convoId);
                } else {
                    conn.rollback();
                    throw new SQLException("Failed to create private chat request.");
                }
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }


    public void updateConversationStatus(int conversationId, String status) throws SQLException {
        String sql = "UPDATE conversations SET status = ? WHERE conversationId = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, status);
            pstmt.setInt(2, conversationId);
            pstmt.executeUpdate();
        }
    }

    public void deleteConversation(int conversationId) throws SQLException {
        String deleteMessagesSql = "DELETE FROM chat_messages WHERE conversationId = ?";
        String deleteParticipantsSql = "DELETE FROM conversation_participants WHERE conversationId = ?";
        String deleteConversationSql = "DELETE FROM conversations WHERE conversationId = ?";
    
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);
    
            // 1. Delete messages associated with the conversation
            try (PreparedStatement pstmt = conn.prepareStatement(deleteMessagesSql)) {
                pstmt.setInt(1, conversationId);
                pstmt.executeUpdate();
            }
    
            // 2. Delete participant records for the conversation
            try (PreparedStatement pstmt = conn.prepareStatement(deleteParticipantsSql)) {
                pstmt.setInt(1, conversationId);
                pstmt.executeUpdate();
            }
    
            // 3. Delete the conversation itself
            try (PreparedStatement pstmt = conn.prepareStatement(deleteConversationSql)) {
                pstmt.setInt(1, conversationId);
                pstmt.executeUpdate();
            }
    
            conn.commit();
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }
            throw e; 
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
    }


    public List<Conversation> getPendingRequestsForUser(int userId) {
        List<Conversation> requests = new ArrayList<>();
        String sql = "SELECT * FROM conversations WHERE conversationType = 'PRIVATE' AND status = 'PENDING' AND (user1Id = ? OR user2Id = ?) AND createdBy != ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setInt(2, userId);
            pstmt.setInt(3, userId);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                requests.add(extractConversation(rs));
            }
        } catch (SQLException e) { 
            e.printStackTrace();
        }
        return requests;
    }

    public List<Conversation> getConversationsForUser(int userId) {
        List<Conversation> convos = new ArrayList<>();
        String sql = "SELECT c.* FROM conversations c " +
                     "JOIN conversation_participants cp ON c.conversationId = cp.conversationId " +
                     "WHERE cp.userId = ? AND c.status = 'ACTIVE'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                convos.add(extractConversation(rs));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return convos;
    }

    public List<User> getParticipants(int conversationId) {
        List<User> participants = new ArrayList<>();
        String sql = "SELECT u.* FROM users u " +
                     "JOIN conversation_participants cp ON u.userId = cp.userId " +
                     "WHERE cp.conversationId = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, conversationId);
            ResultSet rs = pstmt.executeQuery();
            UserDAO userDAO = new UserDAO();
            while (rs.next()) {
                participants.add(userDAO.extractUser(rs));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return participants;
    }

    public String getUserRoleInConversation(int userId, int conversationId) {
        String sql = "SELECT role FROM conversation_participants WHERE userId = ? AND conversationId = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setInt(2, conversationId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) return rs.getString("role");
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    private String getUserRoleInConversation(int userId, int conversationId, Connection conn) throws SQLException {
        String sql = "SELECT role FROM conversation_participants WHERE userId = ? AND conversationId = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setInt(2, conversationId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) return rs.getString("role");
        }
        return null;
    }


    public Conversation find1to1Conversation(int user1Id, int user2Id) {
        String sql = "SELECT * FROM conversations WHERE conversationType = 'PRIVATE' " +
                     "AND ((user1Id = ? AND user2Id = ?) OR (user1Id = ? AND user2Id = ?))";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, user1Id);
            pstmt.setInt(2, user2Id);
            pstmt.setInt(3, user2Id);
            pstmt.setInt(4, user1Id);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) return extractConversation(rs);
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public Conversation findConversationById(int id) {
        String sql = "SELECT * FROM conversations WHERE conversationId = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) return extractConversation(rs);
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }
    
    public boolean isUserParticipant(int userId, int conversationId) {
        String sql = "SELECT 1 FROM conversation_participants WHERE userId = ? AND conversationId = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setInt(2, conversationId);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }


    private Conversation extractConversation(ResultSet rs) throws SQLException {
        Conversation convo = new Conversation();
        convo.setConversationId(rs.getInt("conversationId"));
        convo.setConversationType(rs.getString("conversationType"));
        convo.setConversationName(rs.getString("conversationName"));
        convo.setUser1Id(rs.getInt("user1Id"));
        convo.setUser2Id(rs.getInt("user2Id"));
        convo.setStatus(rs.getString("status"));
        convo.setCreatedBy(rs.getInt("createdBy"));
        convo.setCreatedAt(rs.getTimestamp("createdAt"));
        return convo;
    }
}
