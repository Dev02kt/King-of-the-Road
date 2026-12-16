package com.badlogic.drop.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;

import java.util.EnumMap;
import java.util.EnumSet;

// Owns every music track and sound effect: loading, playing, volume, pausing, and disposing.
// Files are only loaded the first time they are used. A missing file is logged once and then
// stays silent instead of crashing the game, so the code works before every sound file exists.
public class AudioManager {

    private static final float FADE_SECONDS = 0.75f;   // length of the crossfade between tracks

    // ---------------- MUSIC ----------------
    private final EnumMap<MusicTrack, Music> loadedMusic = new EnumMap<>(MusicTrack.class);
    private final EnumSet<MusicTrack> missingMusic = EnumSet.noneOf(MusicTrack.class);

    private MusicTrack currentTrack;
    private Music current;       // the track fading in or playing
    private Music fadingOut;     // the previous track, on its way out
    private float fade = 1f;     // 0 = crossfade just started, 1 = finished
    private float musicVolume = 0.1f;
    private boolean paused = false;

    // ---------------- SOUND EFFECTS ----------------
    private final EnumMap<Sfx, Sound> loadedSounds = new EnumMap<>(Sfx.class);
    private final EnumSet<Sfx> missingSounds = EnumSet.noneOf(Sfx.class);
    private float sfxVolume = 1.1f;

    // One-shots that are faded to silence before the end of their file, to hide a pop there
    private static class FadingSound {
        Sound sound;
        long id;
        float volume;       // volume it started at
        float fadeStart;    // seconds after starting when the fade begins
        float fadeLength;   // seconds the fade takes
        float time;         // seconds since it started
    }
    private final Array<FadingSound> fadingSounds = new Array<>();

    /** Switches to a track. Calling it again with the track already playing does nothing. */
    public void playMusic(MusicTrack track){
        if(track == currentTrack){
            return;
        }

        // Only two tracks ever overlap: cut off anything still fading from an earlier switch
        if(fadingOut != null){
            fadingOut.stop();
        }

        fadingOut = current;
        currentTrack = track;
        current = getMusic(track);
        fade = 0f;

        if(current != null){
            current.setLooping(true);
            current.setVolume(0f);
            current.play();
        }
    }

    /** Fades the current track out to silence. */
    public void stopMusic(){
        if(fadingOut != null){
            fadingOut.stop();
        }
        fadingOut = current;
        current = null;
        currentTrack = null;
        fade = 0f;
    }

    /** Call once per frame. */
    public void update(float delta){
        if(fade < 1f){
            fade = Math.min(fade + delta / FADE_SECONDS, 1f);

            if(current != null){
                current.setVolume(musicVolume * fade);
            }
            if(fadingOut != null){
                fadingOut.setVolume(musicVolume * (1f - fade));
                if(fade >= 1f){
                    fadingOut.stop();
                    fadingOut = null;
                }
            }
        }

        // Fade out one-shots started with playWithFadeOut(), then stop them once silent
        for(int i = fadingSounds.size - 1; i >= 0; i--){
            FadingSound fading = fadingSounds.get(i);
            fading.time += delta;

            if(fading.time < fading.fadeStart){
                continue;
            }

            float left = 1f - (fading.time - fading.fadeStart) / fading.fadeLength;
            if(left <= 0f){
                fading.sound.stop(fading.id);
                fadingSounds.removeIndex(i);
            }
            else{
                fading.sound.setVolume(fading.id, fading.volume * left);
            }
        }

        // Browsers block audio until the first click or key press, so try again when that happens
        boolean playerInput = Gdx.input.justTouched() || Gdx.input.isKeyJustPressed(Input.Keys.ANY_KEY);
        if(current != null && !paused && !current.isPlaying() && playerInput){
            current.play();
        }
    }

    public void setMusicVolume(float volume){
        musicVolume = MathUtils.clamp(volume, 0f, 1f);
        if(current != null){
            current.setVolume(musicVolume * fade);
        }
    }

    public void setSfxVolume(float volume){
        sfxVolume = MathUtils.clamp(volume, 0f, 1f);
    }

    public float getSfxVolume(){
        return sfxVolume;
    }

    /** Plays a one-shot. A small random pitch change stops repeated hits sounding identical. */
    public void play(Sfx sfx){
        Sound sound = getSound(sfx);
        if(sound != null){
            sound.play(sfxVolume, MathUtils.random(0.92f, 1.08f), 0f);
        }
    }

    /** Plays a one-shot at its normal pitch, for sounds that must match each other (like countdown beeps). */
    public void playExact(Sfx sfx){
        Sound sound = getSound(sfx);
        if(sound != null){
            sound.play(sfxVolume);
        }
    }

    /**
     * Plays a one-shot at its normal pitch, then fades it to silence starting fadeStart seconds in,
     * over fadeLength seconds. Hides a pop at the end of a file that stops abruptly.
     */
    public void playWithFadeOut(Sfx sfx, float fadeStart, float fadeLength){
        Sound sound = getSound(sfx);
        if(sound == null){
            return;
        }

        long id = sound.play(sfxVolume);
        if(id == -1){
            return;   // browser audio still locked, nothing is playing
        }

        FadingSound fading = new FadingSound();
        fading.sound = sound;
        fading.id = id;
        fading.volume = sfxVolume;
        fading.fadeStart = fadeStart;
        fading.fadeLength = fadeLength;
        fadingSounds.add(fading);
    }

    /** Loads every sound effect now. In the browser, decoding happens in the background,
     *  and playing a sound before it finishes confuses libGDX, so this must run at startup. */
    public void preloadSounds(){
        for(Sfx sfx : Sfx.values()){
            getSound(sfx);
        }
    }

    /** Starts a looping sound at volume 0 and returns its id, or -1 if the file is missing. */
    public long loop(Sfx sfx){
        Sound sound = getSound(sfx);
        if(sound == null){
            return -1;
        }
        return sound.loop(0f);
    }

    /** Sets a running loop's volume (0 to 1, before the effects volume is applied). */
    public void setLoopVolume(Sfx sfx, long id, float volume){
        Sound sound = loadedSounds.get(sfx);
        if(sound != null && id != -1){
            sound.setVolume(id, volume * sfxVolume);
        }
    }

    /** Sets a running loop's pitch (libGDX allows 0.5 to 2.0). */
    public void setLoopPitch(Sfx sfx, long id, float pitch){
        Sound sound = loadedSounds.get(sfx);
        if(sound != null && id != -1){
            sound.setPitch(id, pitch);
        }
    }

    public void stopLoop(Sfx sfx, long id){
        Sound sound = loadedSounds.get(sfx);
        if(sound != null && id != -1){
            sound.stop(id);
        }
    }

    /** Browser tab hidden: silence everything. */
    public void pause(){
        paused = true;
        if(current != null){
            current.pause();
        }
        if(fadingOut != null){
            fadingOut.stop();
            fadingOut = null;
        }
        // Sound effects are stopped, not paused: libGDX's browser pause/resume loses track of
        // resumed sounds. Loops are restarted by whoever owns them (see CarSounds.pause()).
        for(Sound sound : loadedSounds.values()){
            sound.stop();
        }
        fadingSounds.clear();
    }

    public void resume(){
        paused = false;
        if(current != null){
            current.play();
        }
    }

    public void dispose(){
        for(Music music : loadedMusic.values()){
            music.dispose();
        }
        loadedMusic.clear();

        for(Sound sound : loadedSounds.values()){
            sound.dispose();
        }
        loadedSounds.clear();
    }

    private Music getMusic(MusicTrack track){
        Music music = loadedMusic.get(track);
        if(music == null && !missingMusic.contains(track)){
            FileHandle file = Gdx.files.internal(track.path);
            if(file.exists()){
                music = Gdx.audio.newMusic(file);
                loadedMusic.put(track, music);
            }
            else{
                missingMusic.add(track);
                Gdx.app.error("AudioManager", "Missing music file: " + track.path);
            }
        }
        return music;
    }

    private Sound getSound(Sfx sfx){
        Sound sound = loadedSounds.get(sfx);
        if(sound == null && !missingSounds.contains(sfx)){
            FileHandle file = Gdx.files.internal(sfx.path);
            if(file.exists()){
                sound = Gdx.audio.newSound(file);
                loadedSounds.put(sfx, sound);
            }
            else{
                missingSounds.add(sfx);
                Gdx.app.error("AudioManager", "Missing sound file: " + sfx.path);
            }
        }
        return sound;
    }
}
