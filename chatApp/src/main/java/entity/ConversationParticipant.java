package entity;

import lombok.Data;
import java.util.Date;

@Data
public class ConversationParticipant {
    private int participantId;
    private int conversationId;
    private int userId;
    private String role; // 'ADMIN', 'MEMBER'
    private Date joinedAt;
}