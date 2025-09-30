package controller;

import dao.ConversationDAO;
import dao.UserDAO;
import entity.Conversation;
import entity.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;

@WebServlet("/home")
public class HomeController extends HttpServlet {
    private ConversationDAO conversationDAO;
    private UserDAO userDAO;

    @Override
    public void init() {
        conversationDAO = new ConversationDAO();
        userDAO = new UserDAO();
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
        
        List<Conversation> requests = conversationDAO.getPendingRequestsForUser(currentUser.getUserId());
        // Enhance requests with creator's username
        for(Conversation r : requests) {
            r.setCreator(userDAO.findUserById(r.getCreatedBy()));
        }

        req.setAttribute("pendingRequests", requests);
        req.getRequestDispatcher("home.jsp").forward(req, resp);
    }
}
