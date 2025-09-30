<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>

<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Dashboard</title>
    <%-- Google Fonts for a nicer look (Optional) --%>
    <link href="https://fonts.googleapis.com/css2?family=Roboto:wght@400;500;700&display=swap" rel="stylesheet">

    <style>
        body {
            font-family: 'Roboto', sans-serif;
            background-color: #f4f7f6;
            margin: 0;
            padding: 20px;
            color: #333;
        }

        .dashboard-container { max-width: 900px; margin: 0 auto; }

        .dashboard-header {
            display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px;
        }
        .dashboard-header h2 { margin: 0; color: #2c3e50; }

        .dashboard-nav a {
            color: #3498db; text-decoration: none; margin-left: 20px; font-weight: 500; transition: color 0.3s;
        }
        .dashboard-nav a:hover { color: #2980b9; }

        .cards-grid {
            display: grid; grid-template-columns: repeat(auto-fit, minmax(350px, 1fr)); gap: 25px;
        }

        .card {
            background-color: #fff; border-radius: 8px;
            box-shadow: 0 4px 15px rgba(0,0,0,0.08); padding: 25px;
        }
        .card h3 {
            margin-top: 0; border-bottom: 2px solid #ecf0f1;
            padding-bottom: 15px; margin-bottom: 20px; color: #34495e;
        }

        .form-group { margin-bottom: 15px; }
        .form-group label { display: block; margin-bottom: 5px; font-weight: 500; color: #555; }
        .form-group input[type="text"] {
            width: 100%; padding: 10px; border: 1px solid #ccc;
            border-radius: 5px; box-sizing: border-box;
        }

        .btn {
            background-color: #3498db; color: white; padding: 12px 20px;
            border: none; border-radius: 5px; cursor: pointer;
            font-size: 16px; font-weight: 500; transition: background-color 0.3s;
            width: 100%;
        }
        .btn:hover { background-color: #2980b9; }

        /* Requests */
        .request-list { list-style: none; padding: 0; margin: 0; }
        .request-item {
            display: flex; justify-content: space-between; align-items: center;
            padding: 15px 0; border-bottom: 1px solid #ecf0f1;
        }
        .request-item:last-child { border-bottom: none; }
        .request-item strong { color: #2c3e50; }
        .request-actions form { display: inline; }
        .request-actions button {
            border: none; padding: 8px 12px; border-radius: 5px; color: white;
            cursor: pointer; margin-left: 10px; font-size: 14px; transition: opacity 0.3s;
        }
        .request-actions button:hover { opacity: 0.8; }
        .btn-accept { background-color: #2ecc71; }
        .btn-decline { background-color: #e74c3c; }
    </style>
</head>
<body>
    <div class="dashboard-container">
        <header class="dashboard-header">
            <h2>Welcome, ${sessionScope.user.username}!</h2>
            <nav class="dashboard-nav">
                <a href="users">Find Users</a>
                <a href="chat?mode=loadGlobalChat">Global Chat</a>
                <a href="login?mode=logout">Logout</a>
            </nav>
        </header>

        <main class="cards-grid">
            <%-- Card: Create New Group --%>
            <div class="card">
                <h3>Create a New Group</h3>
                <form action="conversation" method="post">
                    <input type="hidden" name="mode" value="createGroup">
                    <div class="form-group">
                        <label for="groupName">Group Name</label>
                        <input type="text" id="groupName" name="groupName" required placeholder="e.g., Project Team">
                    </div>
                    <button type="submit" class="btn">Create Group</button>
                </form>
            </div>

            <%-- Card: Pending Requests --%>
            <div class="card">
                <h3>Pending Chat Requests</h3>
                <c:if test="${empty pendingRequests}">
                    <p>You have no new chat requests.</p>
                </c:if>
                <ul class="request-list">
                    <c:forEach var="req" items="${pendingRequests}">
                        <li class="request-item">
                            <span>Chat request from <strong>${req.otherUser.username}</strong></span>
                            <div class="request-actions">
                                <%-- Accept --%>
                                <form action="conversation" method="post">
                                    <input type="hidden" name="mode" value="respondPrivate">
                                    <input type="hidden" name="convoId" value="${req.conversationId}">
                                    <input type="hidden" name="response" value="accept">
                                    <button type="submit" class="btn-accept">Accept</button>
                                </form>
                                <%-- Decline --%>
                                <form action="conversation" method="post">
                                    <input type="hidden" name="mode" value="respondPrivate">
                                    <input type="hidden" name="convoId" value="${req.conversationId}">
                                    <input type="hidden" name="response" value="decline">
                                    <button type="submit" class="btn-decline">Decline</button>
                                </form>
                            </div>
                        </li>
                    </c:forEach>
                </ul>
            </div>
        </main>
    </div>
</body>
</html>
