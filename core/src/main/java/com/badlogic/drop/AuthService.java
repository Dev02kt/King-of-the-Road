package com.badlogic.drop;

/** Lets the menu request authentication without depending on browser APIs. */
public interface AuthService {

    void signUp();

    void logIn();

    // Local session status for the menu. Multiplayer identity is verified separately.
    boolean isLoggedIn();
}
