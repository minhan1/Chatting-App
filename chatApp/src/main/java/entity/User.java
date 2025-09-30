package entity;

import lombok.Data;

@Data
public class User {
    private int userId;
    private String username;
    private String password;
    private String email;
    private String userType; // 'HUMAN' or 'BOT'
    private Integer botId;
    
    // New fields for profile
    private String displayName;
    private String profilePicturePath;
}