package com.sign.sign.config;

import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.handler.TextWebSocketHandler;

public class WebSocketHandlerImpl extends TextWebSocketHandler {

    @Override
    public void handleTextMessage(WebSocketSession session, TextMessage message) {
        // Handle the incoming messages here
    }

    public void sendNotification(String message, WebSocketSession session) throws Exception {
        session.sendMessage(new TextMessage(message));
    }
}
