<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>

<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Find Users</title>
    <%-- Recommended: Link to your main stylesheet for a consistent look --%>
    <link rel="stylesheet" href="css/style.css"> 
    <style>
        body { font-family: Arial, sans-serif; background-color: #f4f4f9; color: #333; }
        .container { max-width: 700px; margin: 40px auto; padding: 20px; background: #fff; border-radius: 8px; box-shadow: 0 2px 10px rgba(0,0,0,0.1); }
        .user-list { list-style: none; padding: 0; }
        .user-item { display: flex; justify-content: space-between; align-items: center; padding: 15px; border-bottom: 1px solid #eee; }
        .user-item:last-child { border-bottom: none; }
        .request-btn { background-color: #007bff; color: white; border: none; padding: 8px 15px; border-radius: 5px; cursor: pointer; text-decoration: none; font-size: 0.9em; }
        .request-btn:hover { background-color: #0056b3; }
        .alert-success { padding: 15px; background-color: #d4edda; color: #155724; border: 1px solid #c3e6cb; border-radius: 5px; margin-bottom: 20px; }
        .dashboard-link { display: inline-block; margin-top: 20px; color: #007bff; text-decoration: none; }
        .dashboard-link:hover { text-decoration: underline; }
    </style>
</head>
<body>

    <div class="container">
        <h3>Find Users to Chat With</h3>

        <%-- This success message block from your code is kept --%>
        <c:if test="${param.request_sent == 'true'}">
            <div class="alert-success">
                Chat request sent successfully!
            </div>
        </c:if>

        <ul class="user-list">
            <%-- Using your variable 'userList' and loop variable 'u' --%>
            <c:forEach var="u" items="${userList}">
            
                <%-- Using your condition to filter out the current user and non-human users --%>
                <c:if test="${u.userId != sessionScope.user.userId and u.userType == 'HUMAN'}">
                    <li class="user-item">
                        <span>${u.username}</span>
                        
                        <%-- This form sends a POST request, which is better for this kind of action --%>
                        <form action="conversation" method="post">
                            <%-- The mode 'request' matches your original link and the controller logic [cite: 1] --%>
                            <input type="hidden" name="mode" value="request">
                            <input type="hidden" name="recipientId" value="${u.userId}">
                            <button type="submit" class="request-btn">Send Chat Request</button>
                        </form>
                    </li>
                </c:if>
            </c:forEach>
        </ul>
        
        <a href="home" class="dashboard-link">← Back to Dashboard</a>
    </div>

</body>
</html>