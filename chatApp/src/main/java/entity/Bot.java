package entity;

import lombok.Data;
import java.util.Date;

@Data
public class Bot {
    private int botId;
    private String botName;
    private String botType;
    private String apiKey;
    private Date createdAt;
}
