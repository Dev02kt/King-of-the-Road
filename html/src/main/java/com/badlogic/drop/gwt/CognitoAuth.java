package com.badlogic.drop.gwt;

import com.badlogic.drop.AuthService;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.google.gwt.http.client.Request;
import com.google.gwt.http.client.RequestBuilder;
import com.google.gwt.http.client.RequestCallback;
import com.google.gwt.http.client.RequestException;
import com.google.gwt.http.client.Response;
import com.google.gwt.http.client.URL;
import com.google.gwt.storage.client.Storage;
import com.google.gwt.user.client.Window;

/** Cognito authorization code flow for the browser build. */
public class CognitoAuth implements AuthService {
    // Public app client configuration. The callback must match Cognito exactly.
    private static final String DOMAIN = "https://us-east-2eois1qzbt.auth.us-east-2.amazoncognito.com";
    private static final String CLIENT_ID = "5e12k9n1hdokrti0ecevo37i6h";
    private static final String REDIRECT_URI = getRedirectUri();
    private static final String STATE_KEY = "kotr.oauth.state";
    private static final String VERIFIER_KEY = "kotr.oauth.verifier";

    // Only the pending request survives navigation. Tokens live in this page's memory.
    private String accessToken;
    private String idToken;
    private long expiresAt;
    private boolean busy;

    // Determines the Cognito callback URL based on the current environment
    private static String getRedirectUri() {
        String origin = Window.Location.getProtocol()
            + "//" + Window.Location.getHost();

        switch (origin) {
            case "http://127.0.0.1:8080":
            case "http://localhost:8080":
            case "http://127.0.0.1:8081":
            case "http://localhost:8081":
            case "https://kingoftheroad.lol":
            case "https://www.kingoftheroad.lol":
                return origin + "/index.html";

            default:
                return null;
        }
    }

    public CognitoAuth() {
        // GwtLauncher creates this service on both normal launches and returns from Cognito.
        handleCallback();
    }

    @Override
    public void signUp() {
        openCognito("/signup");
    }

    @Override
    public void logIn() {
        openCognito("/oauth2/authorize");
    }

    @Override
    public boolean isLoggedIn() {
        return accessToken != null && idToken != null && System.currentTimeMillis() < expiresAt;
    }

    private void openCognito(String endpoint) {
        if (busy) return;
        if (REDIRECT_URI == null) {
            Window.alert("Authentication is unavailable on this domain.");
            return;
        }

        busy = true;
        try {
            // State ties the callback to this tab. The verifier proves we initiated the exchange.
            String state = randomHex();
            String verifier = randomHex();
            Storage storage = Storage.getSessionStorageIfSupported();
            if (storage == null) {
                fail("Allow session storage to sign in.");
                return;
            }
            storage.setItem(STATE_KEY, state);
            storage.setItem(VERIFIER_KEY, verifier);
            generateChallenge(verifier, challenge -> {
                if (challenge == null) {
                    fail("Could not prepare the sign-in request.");
                    return;
                }
                redirect(endpoint, state, challenge);
            });
        } catch (RuntimeException e) {
            fail("Sign-in requires browser cryptography and session storage.");
        }
    }

    // Web Crypto provides 256 random bits. Hex gives us 64 URL-safe characters.
    private static native String randomHex() /*-{
        var bytes = $wnd.crypto.getRandomValues(new $wnd.Uint8Array(32));
        var hex = "";
        for (var i = 0; i < bytes.length; i++) {
            hex += ("0" + bytes[i].toString(16)).slice(-2);
        }
        return hex;
    }-*/;

    @jsinterop.annotations.JsFunction
    private interface ChallengeCallback {
        void complete(String challenge);
    }

    // PKCE S256 sends the base64url-encoded SHA-256 digest without trailing padding.
    // Web Crypto completes asynchronously, so Java waits for the callback before navigating.
    private static native void generateChallenge(String verifier, ChallengeCallback callback) /*-{
        var bytes = new $wnd.TextEncoder().encode(verifier);
        $wnd.crypto.subtle.digest("SHA-256", bytes).then($entry(function(hash) {
            var binary = String.fromCharCode.apply(null, new $wnd.Uint8Array(hash));
            callback($wnd.btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, ""));
        }), $entry(function() {
            callback(null);
        }));
    }-*/;

    private void redirect(String endpoint, String state, String challenge) {
        String url = DOMAIN + endpoint
            + "?client_id=" + CLIENT_ID
            + "&response_type=code"
            + "&redirect_uri=" + URL.encodeQueryString(REDIRECT_URI)
            + "&scope=openid%20email"
            + "&state=" + state
            + "&code_challenge=" + challenge
            + "&code_challenge_method=S256";
        busy = false; // The browser may restore this page when the player presses Back.
        Window.Location.assign(url);
    }

    private void handleCallback() {
        if (REDIRECT_URI == null) return;
        String code = Window.Location.getParameter("code");
        String error = Window.Location.getParameter("error");
        if (code == null && error == null) return;

        String state = Window.Location.getParameter("state");
        clearCallbackUrl();
        try {
            Storage storage = Storage.getSessionStorageIfSupported();
            if (storage == null || state == null || !state.equals(storage.getItem(STATE_KEY))) {
                fail("This sign-in request does not match this tab. Please try again.");
                return;
            }

            // Consume a matching request once, including when the player cancelled.
            String verifier = storage.getItem(VERIFIER_KEY);
            storage.removeItem(STATE_KEY);
            storage.removeItem(VERIFIER_KEY);
            if (error != null || code == null || code.isEmpty() || verifier == null) {
                fail("Sign-in was cancelled or could not be completed. Please try again.");
                return;
            }
            exchangeCodeForTokens(code, verifier);
        } catch (RuntimeException e) {
            fail("Could not complete sign-in. Please try again.");
        }
    }

    // Remove OAuth parameters from the current history entry without restarting the game.
    private static native void clearCallbackUrl() /*-{
        var url = new $wnd.URL($wnd.location.href);
        ["code", "state", "error", "error_description", "error_uri"].forEach(function(key) {
            url.searchParams["delete"](key);
        });
        $wnd.history.replaceState($wnd.history.state, "", url.href);
    }-*/;

    private void exchangeCodeForTokens(String code, String verifier) {
        busy = true;
        RequestBuilder request = new RequestBuilder(RequestBuilder.POST, DOMAIN + "/oauth2/token");
        request.setHeader("Content-Type", "application/x-www-form-urlencoded");
        request.setTimeoutMillis(15000);

        // Cognito checks the original verifier against the challenge sent before navigation.
        String body = "grant_type=authorization_code"
            + "&client_id=" + CLIENT_ID
            + "&code=" + URL.encodeQueryString(code)
            + "&redirect_uri=" + URL.encodeQueryString(REDIRECT_URI)
            + "&code_verifier=" + URL.encodeQueryString(verifier);
        try {
            request.sendRequest(body, new RequestCallback() {
                @Override
                public void onResponseReceived(Request request, Response response) {
                    if (response.getStatusCode() != 200) {
                        fail("Cognito could not complete sign-in. Please try again.");
                        return;
                    }
                    acceptTokens(response.getText());
                }

                @Override
                public void onError(Request request, Throwable error) {
                    fail("Could not reach Cognito. Please try again.");
                }
            });
        } catch (RequestException e) {
            fail("Could not send the sign-in request.");
        }
    }

    private void acceptTokens(String response) {
        try {
            JsonValue tokens = new JsonReader().parse(response);
            String access = tokens.getString("access_token");
            String identity = tokens.getString("id_token");
            int lifetime = tokens.getInt("expires_in");
            if (access == null || access.isEmpty() || identity == null || identity.isEmpty() || lifetime <= 0) {
                fail("Cognito returned an incomplete session.");
                return;
            }
            accessToken = access;
            idToken = identity;
            expiresAt = System.currentTimeMillis() + lifetime * 1000L;
            busy = false;
        } catch (RuntimeException e) {
            fail("Could not read the sign-in response.");
        }
    }

    private void fail(String message) {
        busy = false;
        Window.alert(message);
    }
}
