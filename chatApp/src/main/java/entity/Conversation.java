package entity;

import lombok.Data;
import java.util.Date;
import java.util.List;

@Data
public class Conversation {
    private int conversationId;
    private String conversationType; // 'GLOBAL', 'PRIVATE', 'GROUP'
    private String conversationName;
    private Integer user1Id;
    private Integer user2Id;
    private String status; // 'PENDING', 'ACCEPTED', 'DECLINED', 'ACTIVE'
    private int createdBy;
    private Date createdAt;

    // Transient fields (not in DB) for holding extra data for the UI
    private List<User> participants;
    private User otherUser; // For 1-to-1 chats
    private User creator;   // For requests
}