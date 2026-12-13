package com.badlogic.drop.audio;

// Every music track in the game. Teammates only use these names, never file paths.
public enum MusicTrack {
    MENU("audio/music/menu.mp3"),     // for the menu screen (multiplayer branch)
    LOBBY("audio/music/lobby.mp3"),   // for the lobby screen (multiplayer branch)
    RACE("audio/music/race.mp3");

    public final String path;

    MusicTrack(String path){
        this.path = path;
    }
}
