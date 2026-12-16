package com.badlogic.drop.audio;

import com.badlogic.drop.car.Car;
import com.badlogic.drop.car.CarListener;
import com.badlogic.drop.map.ObstacleType;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;

// All the sounds one car makes: engine, screech, reverse beep, plus hits and the explosion.
public class CarSounds implements CarListener {

    // ---------------- TUNING ----------------
    private static final float ENGINE_IDLE_PITCH = 0.7f;    // libGDX allows pitch from 0.5 to 2.0
    private static final float ENGINE_MAX_PITCH = 1.8f;
    private static final float FULL_PITCH_SPEED = 100f;     // speed at which the engine is highest
    private static final float ENGINE_VOLUME_GAS = 0.6f;    // holding W: louder
    private static final float ENGINE_VOLUME_COAST = 0.35f;
    private static final float SCREECH_MIN_SPEED = 50f;     // no screeching at low speed
    private static final float SCREECH_VOLUME = 0.2f;
    private static final float REVERSE_VOLUME = 0.4f;
    private static final float OFFROAD_VOLUME_SCALE = 0.35f; // offroad_loop.wav is much louder than the engine
    private static final float FADE_RATE = 6f;              // how fast loops fade in and out
    // ----------------------------------------

    private final AudioManager audio;
    private final Car car;

    private boolean audioUnlocked = false;   // true after the first key press
    private long engineId = -1;
    private long screechId = -1;
    private long reverseId = -1;
    private long offroadId = -1;
    private float engineVolume, screechVolume, reverseVolume, offroadVolume;

    public CarSounds(AudioManager audio, Car car){
        this.audio = audio;
        this.car = car;
        car.setListener(this);
    }

    /** Call once per frame, after car.update(). */
    public void update(float delta){
        if(car.isDestroyed()){
            return;   // loops were stopped in onDestroyed()
        }

        // Browsers block audio until the first key press, so start the loops then
        if(!audioUnlocked){
            if(!Gdx.input.isKeyPressed(Keys.ANY_KEY)){
                return;
            }
            audioUnlocked = true;
        }

        // A loop that couldn't start yet (id -1), or was stopped by pause(), is (re)started here
        if(engineId == -1)  engineId = audio.loop(Sfx.ENGINE);
        if(screechId == -1) screechId = audio.loop(Sfx.TIRE_SCREECH);
        if(reverseId == -1) reverseId = audio.loop(Sfx.REVERSE_BEEP);
        if(offroadId == -1) offroadId = audio.loop(Sfx.OFFROAD);

        float speed = Math.abs(car.getSpeed());
        boolean offRoad = !car.isOnRoad();

        // Engine: always running; pitch follows speed, louder while holding W
        float speedRatio = Math.min(speed / FULL_PITCH_SPEED, 1f);
        float driveVolume = car.isAccelerating() ? ENGINE_VOLUME_GAS : ENGINE_VOLUME_COAST;
        float drivePitch = ENGINE_IDLE_PITCH + (ENGINE_MAX_PITCH - ENGINE_IDLE_PITCH) * speedRatio;

        // Off the road, the off-road sound takes over from the engine
        engineVolume = approach(engineVolume, offRoad ? 0f : driveVolume, FADE_RATE * delta);
        offroadVolume = approach(offroadVolume,
            offRoad ? driveVolume * OFFROAD_VOLUME_SCALE : 0f, FADE_RATE * delta);
        audio.setLoopPitch(Sfx.ENGINE, engineId, drivePitch);
        audio.setLoopPitch(Sfx.OFFROAD, offroadId, drivePitch);
        audio.setLoopVolume(Sfx.ENGINE, engineId, engineVolume);
        audio.setLoopVolume(Sfx.OFFROAD, offroadId, offroadVolume);

        // Screech: hard braking, fast turning, or spinning on oil
        boolean screeching = car.isSliding()
            || (speed > SCREECH_MIN_SPEED && (car.isBraking() || car.getSteering() != 0));
        screechVolume = approach(screechVolume, screeching ? SCREECH_VOLUME : 0f, FADE_RATE * delta);
        audio.setLoopVolume(Sfx.TIRE_SCREECH, screechId, screechVolume);

        // Reverse beep: only while S is actually driving the car backwards, and silent off the road
        boolean beeping = car.isReversing() && !offRoad;
        reverseVolume = approach(reverseVolume, beeping ? REVERSE_VOLUME : 0f, FADE_RATE * delta);
        audio.setLoopVolume(Sfx.REVERSE_BEEP, reverseId, reverseVolume);
    }

    /** Browser tab hidden: stop the loops. update() restarts them fresh once the game resumes. */
    public void pause(){
        audio.stopLoop(Sfx.ENGINE, engineId);
        audio.stopLoop(Sfx.TIRE_SCREECH, screechId);
        audio.stopLoop(Sfx.REVERSE_BEEP, reverseId);
        audio.stopLoop(Sfx.OFFROAD, offroadId);
        engineId = -1;
        screechId = -1;
        reverseId = -1;
        offroadId = -1;
        engineVolume = 0f;
        screechVolume = 0f;
        reverseVolume = 0f;
        offroadVolume = 0f;
    }

    @Override
    public void onObstacleHit(ObstacleType type){
        switch(type){
            case CONE:
                audio.play(Sfx.HIT_CONE);
                break;

            case CRATE:
                audio.play(Sfx.HIT_CRATE);
                break;

            case DRUM:
                audio.play(Sfx.HIT_DRUM);
                break;

            case TIRES:
                audio.play(Sfx.HIT_TIRES);
                break;

            case BARRICADE:
                audio.play(Sfx.HIT_BARRICADE);
                break;

            default:
                break;   // OIL_SPILL has its own event
        }
    }

    @Override
    public void onOilSlide(){
        audio.play(Sfx.OIL_SPLAT);
    }

    @Override
    public void onDestroyed(){
        audio.play(Sfx.EXPLOSION);
        audio.stopLoop(Sfx.ENGINE, engineId);
        audio.stopLoop(Sfx.TIRE_SCREECH, screechId);
        audio.stopLoop(Sfx.REVERSE_BEEP, reverseId);
        audio.stopLoop(Sfx.OFFROAD, offroadId);
    }

    private static float approach(float value, float target, float step){
        if(value < target) return Math.min(value + step, target);
        return Math.max(value - step, target);
    }
}
