package entity;

import lombok.Data;
import java.util.Date;

@Data
public class ChatMessage {
    private int messageId;
    private int conversationId;
    private int senderId;
    private String messageText;
    private String filePath;
    private Date timestamp;

    // Transient fields for UI and WebSocket
    private String senderUsername;
    private String messageType; // e.g., "NEW_MESSAGE", "USER_JOINED"
}