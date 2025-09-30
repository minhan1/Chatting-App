package controller;

import dao.UserDAO;
import entity.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;

@WebServlet("/register")
public class RegisterController extends HttpServlet {
    private UserDAO userDAO;

    @Override
    public void init() {
        userDAO = new UserDAO();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        // Delegate GET to POST so everything is handled in one place
        doPost(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String action = req.getParameter("action");
        if (action == null) {
            action = "showForm"; // default
        }

        switch (action) {
            case "register": {
                String username = req.getParameter("username");
                String password = req.getParameter("password");
                String email = req.getParameter("email");

                // Basic validation
                if (username == null || username.isEmpty() ||
                    password == null || password.isEmpty() ||
                    email == null || email.isEmpty()) {

                    req.setAttribute("error", "All fields are required.");
                    req.getRequestDispatcher("register.jsp").forward(req, resp);
                    return;
                }

                User newUser = new User();
                newUser.setUsername(username);
                newUser.setPassword(password); // ⚠️ hash in production
                newUser.setEmail(email);

                if (userDAO.register(newUser)) {
                    // Success → redirect to login
                    resp.sendRedirect("login.jsp?registered=true");
                } else {
                    // Failed (duplicate or DB error)
                    req.setAttribute("error",
                            "Registration failed. Username or email may already exist.");
                    req.getRequestDispatcher("register.jsp").forward(req, resp);
                }
                break;
            }

            case "showForm":
            default: {
                // Just display the registration page
                req.getRequestDispatcher("register.jsp").forward(req, resp);
                break;
            }
        }
    }
}
