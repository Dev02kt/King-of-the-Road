package com.badlogic.drop.audio;

// Every sound effect in the game. Teammates only use these names, never file paths.
public enum Sfx {
    // Loops: use WAV. MP3 adds a short silence at the start and end, which makes loops click.
    ENGINE("audio/sfx/engine_loop.wav"),
    TIRE_SCREECH("audio/sfx/screech_loop.wav"),
    REVERSE_BEEP("audio/sfx/reverse_beep_loop.wav"),
    OFFROAD("audio/sfx/offroad_loop.wav"),   // replaces the engine and reverse beep off the road

    // One-shots
    HIT_CONE("audio/sfx/hit_cone.mp3"),
    HIT_CRATE("audio/sfx/hit_crate.mp3"),
    HIT_DRUM("audio/sfx/hit_drum.mp3"),
    HIT_TIRES("audio/sfx/hit_tires.mp3"),
    HIT_BARRICADE("audio/sfx/hit_barricade.mp3"),
    OIL_SPLAT("audio/sfx/oil_splat.mp3"),
    EXPLOSION("audio/sfx/explosion.mp3"),

    // Countdown: a beep on each red light, a longer higher BOOOP on green
    COUNTDOWN_BEEP("audio/sfx/countdown_beep.mp3"),
    COUNTDOWN_GO("audio/sfx/countdown_go.mp3"),

    // Menus
    UI_CLICK("audio/sfx/ui_click.mp3");

    public final String path;

    Sfx(String path){
        this.path = path;
    }
}
