package dao;

import entity.ChatMessage;
import databasesetup.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Date;

public class ChatMessageDAO {

    public void saveMessage(ChatMessage message) throws SQLException {
        String sql = "INSERT INTO chat_messages (conversationId, senderId, messageText, filePath, timestamp) VALUES (?, ?, ?, ?, ?)";
        
        try (Connection conn = DBConnection.getConnection(); 
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setInt(1, message.getConversationId());
            ps.setInt(2, message.getSenderId());
            ps.setString(3, message.getMessageText());
            ps.setString(4, message.getFilePath());
            
            if (message.getTimestamp() != null) {
                ps.setTimestamp(5, new java.sql.Timestamp(message.getTimestamp().getTime()));
            } else {
                ps.setNull(5, java.sql.Types.TIMESTAMP);
            }
            
            ps.executeUpdate();
        }
    }

    public List<ChatMessage> getMessagesByConversation(int conversationId) {
        List<ChatMessage> messages = new ArrayList<>();
        String sql = "SELECT cm.*, u.username as senderUsername FROM chat_messages cm " +
                     "JOIN users u ON cm.senderId = u.userId " +
                     "WHERE cm.conversationId = ? ORDER BY cm.timestamp ASC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, conversationId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    ChatMessage msg = new ChatMessage();
                    msg.setMessageId(rs.getInt("messageId"));
                    msg.setConversationId(rs.getInt("conversationId"));
                    msg.setSenderId(rs.getInt("senderId"));
                    msg.setMessageText(rs.getString("messageText"));
                    msg.setFilePath(rs.getString("filePath"));
                    msg.setTimestamp(rs.getTimestamp("timestamp"));
                    msg.setSenderUsername(rs.getString("senderUsername"));
                    messages.add(msg);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return messages;
    }
}