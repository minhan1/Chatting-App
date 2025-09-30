package dao;






import java.sql.*;

import databasesetup.DBConnection;
import entity.Bot;

public class BotDAO {
	private Connection connection;

    

	public BotDAO(Connection connection) {
        this.connection = connection;
    }

 public boolean createBot(Bot bot) {
     String botSql = "Insert into bots (botName, botType, apiKey) values (?, ?, ?)";
     String userSql = "Insert into users (username, password, email, userType, botId) values (?, ?, ?, 'BOT', ?)";
    

     try {
         connection.setAutoCommit(false); 

         int newBotId;
         try (PreparedStatement botStmt = connection.prepareStatement(botSql, Statement.RETURN_GENERATED_KEYS)) {
             botStmt.setString(1, bot.getBotName());
             botStmt.setString(2, bot.getBotType());
             botStmt.setString(3, bot.getApiKey());
             botStmt.executeUpdate();
             
             try (ResultSet generatedKeys = botStmt.getGeneratedKeys()) {
                 if (generatedKeys.next()) {
                     newBotId = generatedKeys.getInt(1);
                 } else {
                     throw new SQLException("Creating bot failed, no ID obtain");
                 }
             }
         }


         try (PreparedStatement userStmt = connection.prepareStatement(userSql)) {
             userStmt.setString(1, bot.getBotName()); 
             userStmt.setString(2, "N/A");
             userStmt.setString(3, bot.getBotName().toLowerCase() + "@bot.local");
             userStmt.setInt(4, newBotId);
             userStmt.executeUpdate();
         }

 
         connection.commit();
         return true;

     } catch (SQLException e) {
         e.printStackTrace();
         if (connection != null) {
             try {
                 connection.rollback();
             } catch (SQLException ex) {
                 ex.printStackTrace();
             }
         }
         return false;
     } finally {
         if (connection != null) {
             try {
                 connection.setAutoCommit(true);
                 connection.close();
             } catch (SQLException e) {
                 e.printStackTrace();
             }
         }
     }
 }
}