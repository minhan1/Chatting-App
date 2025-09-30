<%@ page contentType="text/html;charset=UTF-8" language="java"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/functions" prefix="fn"%>

<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Chat | ${currentConversation.conversationName}</title>
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/5.15.4/css/all.min.css">
    <link rel="stylesheet" href="css/style.css">
    <style>
        /* Styles for Modal */
        .modal { display: none; position: fixed; z-index: 1000; left: 0; top: 0; width: 100%; height: 100%; overflow: auto; background-color: rgba(0, 0, 0, 0.4); }
        .modal-content { background-color: #fefefe; margin: 10% auto; padding: 20px; border: 1px solid #888; width: 80%; max-width: 500px; border-radius: 8px; position: relative; }
        .close-btn { color: #aaa; float: right; font-size: 28px; font-weight: bold; position: absolute; top: 10px; right: 20px; }
        .close-btn:hover, .close-btn:focus { color: black; text-decoration: none; cursor: pointer; }
        .participant-list { list-style: none; padding: 0; }
        .participant-item { display: flex; justify-content: space-between; align-items: center; padding: 8px 0; border-bottom: 1px solid #eee; }
        .kick-btn, .leave-btn, .manage-btn { background-color: #f44336; color: white; border: none; padding: 5px 10px; border-radius: 4px; cursor: pointer; font-size: 0.8em; }
        .leave-btn { background-color: #f44336; margin-left: 15px; }
        .manage-btn { background-color: #2196F3; margin-left: auto; }
        .add-member-form select { width: 100%; padding: 8px; margin-top: 10px; }
        .add-member-form button { margin-top: 10px; background-color: #4CAF50; color: white; padding: 10px; border: none; cursor: pointer; width: 100%; }
    </style>
</head>
<body>
    <div class="chat-container">
        <aside class="sidebar" id="sidebar">
            <div class="sidebar-header">
                <h4>${sessionScope.user.username}</h4>
                <a href="login?mode=logout" style="color: white; text-decoration: none;" title="Logout"><i class="fas fa-sign-out-alt"></i></a>
            </div>
            <nav class="chat-nav">
                <a href="home"><i class="fas fa-home"></i> <span class="nav-text">Dashboard</span></a>
                <a href="users"><i class="fas fa-user-plus"></i> <span class="nav-text">New Chat</span></a>
            </nav>
            <div class="conversation-list">
                <a href="chat?mode=loadGlobalChat" class="conversation-item ${currentConversation.conversationId == 1 ? 'active' : ''}">
                    <i class="fas fa-globe"></i> <span class="nav-text">Global Chat</span>
                </a>
                <a href="chat?mode=loadAiChat" class="conversation-item">
                    <i class="fas fa-robot"></i> <span class="nav-text">Chat with AI</span>
                </a>
                <h5 class="nav-text">Groups</h5>
                <c:forEach var="convo" items="${sidebarConversations}">
                    <c:if test="${convo.conversationType == 'GROUP'}">
                        <a href="chat?mode=loadChat&convoId=${convo.conversationId}" class="conversation-item ${convo.conversationId == currentConversation.conversationId ? 'active' : ''}">
                            <i class="fas fa-users"></i> <span class="nav-text">${convo.conversationName}</span>
                        </a>
                    </c:if>
                </c:forEach>
                <h5 class="nav-text">People</h5>
                <c:forEach var="convo" items="${sidebarConversations}">
                    <c:if test="${convo.conversationType == 'PRIVATE'}">
                        <a href="chat?mode=loadChat&convoId=${convo.conversationId}" class="conversation-item ${convo.conversationId == currentConversation.conversationId ? 'active' : ''}">
                            <i class="fas fa-user"></i> <span class="nav-text">${convo.otherUser.username}</span>
                        </a>
                    </c:if>
                </c:forEach>
            </div>
        </aside>

        <main class="chat-panel">
            <header class="chat-header">
                <h4>
                    <c:choose>
                        <c:when test="${currentConversation.conversationType == 'PRIVATE'}">Chat with ${currentConversation.otherUser.username}</c:when>
                        <c:otherwise>${currentConversation.conversationName}</c:otherwise>
                    </c:choose>
                </h4>
                <c:if test="${currentConversation.conversationType == 'GROUP'}">
                    <c:if test="${currentUserRole == 'ADMIN'}">
                        <button id="manageGroupBtn" class="manage-btn"><i class="fas fa-cog"></i> Manage</button>
                    </c:if>
                    <form action="conversation?mode=leaveGroup" method="post" style="display: inline;">
                        <input type="hidden" name="convoId" value="${currentConversation.conversationId}">
                        <button type="submit" class="leave-btn" onclick="return confirm('Are you sure you want to leave this group?');">
                            <i class="fas fa-sign-out-alt"></i> Leave
                        </button>
                    </form>
                </c:if>
            </header>

            <div class="message-area" id="message-area">
                <c:forEach var="msg" items="${messages}">
                    <div class="message-bubble-wrapper ${msg.senderId == sessionScope.user.userId ? 'sent-wrapper' : 'received-wrapper'}">
                        <c:if test="${currentConversation.conversationType != 'PRIVATE' and msg.senderId != sessionScope.user.userId}">
                            <div class="sender-name">${msg.senderUsername}</div>
                        </c:if>
                        <div class="message-bubble">
                            <p>${msg.messageText}</p>
                            <span class="timestamp">${fn:substring(msg.timestamp, 11, 16)}</span>
                        </div>
                    </div>
                </c:forEach>
            </div>

            <footer class="chat-footer">
                <form action="chat" method="post" class="message-form" enctype="multipart/form-data">
                    <input type="hidden" name="mode" value="sendMessage">
                    <input type="hidden" name="conversationId" value="${currentConversation.conversationId}">
                    <textarea name="messageText" placeholder="Type a message..." required></textarea>
                    <c:if test="${currentConversation.conversationType == 'PRIVATE'}">
                        <label for="file-upload" class="send-btn" style="cursor: pointer;"><i class="fas fa-paperclip"></i></label>
                        <input id="file-upload" type="file" name="file" style="display: none;" />
                    </c:if>
                    <button type="submit" class="send-btn"><i class="fas fa-paper-plane"></i></button>
                </form>
            </footer>
        </main>
    </div>

    <c:if test="${currentConversation.conversationType == 'GROUP' && currentUserRole == 'ADMIN'}">
        <div id="manageGroupModal" class="modal">
            <div class="modal-content">
                <span class="close-btn">&times;</span>
                <h3>Manage Group: ${currentConversation.conversationName}</h3><hr>
                <h4>Participants</h4>
                <ul class="participant-list">
                    <c:forEach var="p" items="${currentConversation.participants}">
                        <li class="participant-item">
                            <span>${p.username} <c:if test="${p.userId == currentConversation.createdBy}">(Creator)</c:if></span>
                            <c:if test="${p.userId != sessionScope.user.userId}">
                                <form action="conversation?mode=kickUser" method="post" style="display: inline;">
                                    <input type="hidden" name="convoId" value="${currentConversation.conversationId}">
                                    <input type="hidden" name="userId" value="${p.userId}">
                                    <button type="submit" class="kick-btn">Kick</button>
                                </form>
                            </c:if>
                        </li>
                    </c:forEach>
                </ul><hr>
                <h4>Add New Members</h4>
                <c:choose>
                    <c:when test="${not empty nonParticipants}">
                        <form action="conversation?mode=addMembers" method="post" class="add-member-form">
                            <input type="hidden" name="convoId" value="${currentConversation.conversationId}">
                            <select name="userIdsToAdd" multiple required size="5">
                                <c:forEach var="user" items="${nonParticipants}">
                                    <option value="${user.userId}">${user.username}</option>
                                </c:forEach>
                            </select>
                            <button type="submit">Add Selected Members</button>
                        </form>
                    </c:when>
                    <c:otherwise>
                        <p>All users are already in this group.</p>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>
    </c:if>

    <script>
        document.addEventListener("DOMContentLoaded", function() {
            const messageArea = document.getElementById('message-area');
            if(messageArea) {
                messageArea.scrollTop = messageArea.scrollHeight;
            }

            // --- Modal Logic ---
            const modal = document.getElementById('manageGroupModal');
            const btn = document.getElementById('manageGroupBtn');
            const span = document.getElementsByClassName('close-btn')[0];

            if (btn) {
                btn.onclick = function() { modal.style.display = 'block'; }
            }
            if (span) {
                span.onclick = function() { modal.style.display = 'none'; }
            }
            window.onclick = function(event) {
                if (event.target == modal) {
                    modal.style.display = 'none';
                }
            }
        });
    </script>
</body>
</html>