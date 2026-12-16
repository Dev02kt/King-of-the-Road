package com.mygame.backend.multiplayer;

// this class configures the websocket clients
// it tells them where and how to connect to spring boot

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.beans.factory.annotation.Value;


@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    @Value("${app.allowed-origins}")
    private String[] allowedOrigins;

    // "/KOTR" is the URL route registered with the server
    // it's a websocket endpoint that listens for connections
    // it allows connections at frontend origin

    // this code is for local development, but /KOTR can stay the same
    // when deploying the address should be something like:
    // wss://backend-domain.com/KOTR

    // (wss:// means it's an encrypted websocket connection)

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(gameWebSocketHandler(), "/KOTR")
            .setAllowedOrigins(allowedOrigins);
    }

    // a bean is an object that spring boot creates and manages
    @Bean
    public WebSocketHandler gameWebSocketHandler() {
        return new GameWebSocketHandler();
    }
}


