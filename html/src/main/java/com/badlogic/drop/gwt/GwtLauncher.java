package com.badlogic.drop.gwt;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.backends.gwt.GwtApplication;
import com.badlogic.gdx.backends.gwt.GwtApplicationConfiguration;
import com.badlogic.drop.Main;
import com.github.czyzby.websocket.GwtWebSockets;
import com.google.gwt.user.client.Window;

/** Launches the GWT application. */
public class GwtLauncher extends GwtApplication {

    // Determines the backend address based on where the game is hosted
    private String getBackendUrl() {
        String hostname = Window.Location.getHostName();
        String port = Window.Location.getPort();

        // Separate local GWT development server
        if (("localhost".equals(hostname) || "127.0.0.1".equals(hostname))
            && "8080".equals(port)) {
            return "http://" + hostname + ":8081";
        }

        // Combined local application or production server
        return Window.Location.getProtocol() + "//" + Window.Location.getHost();
    }

    // Determines the WebSocket address using the backend URL
    private String getWebSocketUrl() {
        String backendUrl = getBackendUrl();

        if (backendUrl.startsWith("https://")) {
            return "wss://" + backendUrl.substring(8) + "/KOTR";
        }

        return "ws://" + backendUrl.substring(7) + "/KOTR";
    }


        @Override
        public GwtApplicationConfiguration getConfig () {
            // Resizable application, uses available space in browser with no padding:
            GwtApplicationConfiguration cfg = new GwtApplicationConfiguration(true);
            cfg.padVertical = 0;
            cfg.padHorizontal = 0;
            return cfg;
            // If you want a fixed size application, comment out the above resizable section,
            // and uncomment below:
            //return new GwtApplicationConfiguration(640, 480);
        }
        @Override
        public ApplicationListener createApplicationListener () {

            // Initiating web sockets module - safe to call before creating application listener:
            GwtWebSockets.initiate(); // calls the method from the websocket library

            // We can push CognitoAuth since CognitoAuth implements AuthService
            return new Main(
                new CognitoAuth(),
                getBackendUrl(),
                getWebSocketUrl()
            );
        }
}
