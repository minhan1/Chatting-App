// In webapp/js/script.js

window.addEventListener('load', function() {
    // Auto-scroll to the bottom of the message area
    const messageArea = document.getElementById('message-area');
    if (messageArea) {
        messageArea.scrollTop = messageArea.scrollHeight;
    }
});

// Future enhancements:
// 1. AJAX for sending messages without page reload.
// 2. WebSockets for real-time message receiving.