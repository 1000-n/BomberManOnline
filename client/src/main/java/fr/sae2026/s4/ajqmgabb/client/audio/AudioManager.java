package fr.sae2026.s4.ajqmgabb.client.audio;

import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.net.URL;

/**
 * Singleton manager responsible for handling all audio playback within the client.
 * <p>
 * This class pre-loads all sound assets into memory at startup to prevent I/O bottlenecks
 * (like freezing or stuttering) during active gameplay. It uses two distinct strategies:
 * <ul>
 * <li><b>Clips:</b> Used for continuous looping sounds (e.g., Background Ambiance, Nuclear Alarm).</li>
 * <li><b>Byte Arrays:</b> Short, frequent sound effects (e.g., Explosions) are cached as raw bytes.
 * This allows the engine to quickly spawn multiple overlapping audio threads playing the exact same
 * sound simultaneously without re-reading the disk.</li>
 * </ul>
 */
public class AudioManager {

    private static AudioManager instance;

    private Clip    ambianceClip;
    private Clip    nuclearAlarmClip;

    /** Keeps a reference to the currently playing victory music Clip so it can be interrupted/stopped if needed. */
    private Clip    currentWinClip;
    private boolean muted  = false;
    private float   volume = 0.5f;
    private byte[]      explosionBytes;
    private AudioFormat explosionFormat;

    private byte[]      bigBoomBytes;
    private AudioFormat bigBoomFormat;

    private byte[]      winBytes;
    private AudioFormat winFormat;

    /**
     * Private constructor to enforce the Singleton pattern.
     * During initialization, it attempts to resolve and load all essential audio files.
     * Looping sounds are loaded directly into JavaFX/AWT Clips, while sound effects
     * are extracted into raw byte arrays for fast, concurrent access.
     */
    private AudioManager() {
        System.out.println("[Audio] Workdir : " + new File(".").getAbsolutePath());
        ambianceClip     = tryLoad("Ambiance.wav");
        nuclearAlarmClip = tryLoad("Nuclear Alarm Siren.wav");

        Object[] expData  = loadSoundBytes("Explosion.wav");
        if (expData != null) { explosionBytes = (byte[]) expData[0]; explosionFormat = (AudioFormat) expData[1]; }

        Object[] bbData   = loadSoundBytes("BigBoom.wav");
        if (bbData  != null) { bigBoomBytes   = (byte[]) bbData[0];  bigBoomFormat   = (AudioFormat) bbData[1]; }

        Object[] winData  = loadSoundBytes("win.wav");
        if (winData != null) { winBytes       = (byte[]) winData[0]; winFormat       = (AudioFormat) winData[1]; }
    }

    /**
     * Retrieves the global instance of the AudioManager, creating it if it doesn't exist yet.
     *
     * @return The Singleton instance of the AudioManager.
     */
    public static AudioManager getInstance() {
        if (instance == null) instance = new AudioManager();
        return instance;
    }

    /**
     * Starts playing the background ambiance music.
     * The track is reset to the beginning and set to loop continuously.
     * If the manager is currently muted or the clip failed to load, this does nothing.
     */
    public void play() {
        if (ambianceClip == null || muted) return;
        ambianceClip.setFramePosition(0);
        ambianceClip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    /**
     * Pauses the background ambiance music if it is currently playing.
     */
    public void pause() {
        if (ambianceClip != null && ambianceClip.isRunning()) ambianceClip.stop();
    }

    /**
     * Plays a standard bomb explosion sound effect.
     * Uses the pre-loaded byte array to allow multiple explosions to overlap perfectly.
     */
    public void playExplosion() {
        playOnce(explosionBytes, explosionFormat);
    }

    /**
     * Plays the victory fanfare.
     * This method automatically stops the background ambiance, spawns a new Clip from the
     * cached victory bytes, and attaches a listener to properly dispose of the resources
     * once the song finishes.
     */
    public void playWin() {
        if (ambianceClip != null) ambianceClip.stop();
        if (winBytes == null) return;
        try {
            AudioInputStream ais = new AudioInputStream(
                    new ByteArrayInputStream(winBytes), winFormat,
                    winBytes.length / winFormat.getFrameSize());
            Clip c = AudioSystem.getClip();
            c.open(ais);
            applyGain(c);
            c.addLineListener(e -> {
                if (e.getType() == LineEvent.Type.STOP) {
                    c.close();
                    if (currentWinClip == c) currentWinClip = null;
                }
            });
            currentWinClip = c;
            if (!muted) c.start();
        } catch (Exception e) {
            System.err.println("[Audio] Erreur win.wav : " + e.getMessage());
        }
    }

    /**
     * Interrupts and gracefully closes the victory fanfare if it is currently playing.
     */
    public void stopWin() {
        if (currentWinClip != null) {
            currentWinClip.stop();
            currentWinClip.close();
            currentWinClip = null;
        }
    }

    /** * Triggers the continuous nuclear alarm siren.
     * Since the clip is pre-loaded, playback starts instantaneously.
     */
    public void playNuclearAlarm() {
        if (muted || nuclearAlarmClip == null) return;
        if (nuclearAlarmClip.isRunning()) return;
        nuclearAlarmClip.setFramePosition(0);
        nuclearAlarmClip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    /** * Cuts off the nuclear alarm siren and triggers the massive "BigBoom" explosion sound effect.
     * The alarm clip is reset to position 0 so it is ready for the next match.
     */
    public void stopNuclearAlarmAndPlayBigBoom() {
        if (nuclearAlarmClip != null) {
            nuclearAlarmClip.stop();
            nuclearAlarmClip.setFramePosition(0);
        }
        playOnce(bigBoomBytes, bigBoomFormat);
    }

    /**
     * Completely halts all audio playback immediately (ambiance, alarms, and victory music).
     */
    public void stop() {
        if (ambianceClip     != null) { ambianceClip.stop(); }
        if (nuclearAlarmClip != null) { nuclearAlarmClip.stop(); }
        stopWin();
    }

    /**
     * Toggles the global mute state.
     * If muted, it pauses the background music. If unmuted, it attempts to resume
     * the background ambiance loop.
     */
    public void toggleMute() {
        muted = !muted;
        if (muted) pause();
        else if (ambianceClip != null && !ambianceClip.isRunning()) ambianceClip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    /**
     * @return {@code true} if the audio manager is currently muted.
     */
    public boolean isMuted()  { return muted; }

    /**
     * Adjusts the global playback volume.
     *
     * @param v The desired volume as a linear fraction between 0.0 (silent) and 1.0 (max).
     */
    public void setVolume(double v) {
        volume = (float) Math.max(0.0, Math.min(1.0, v));
        applyGain(ambianceClip);
        applyGain(nuclearAlarmClip);
    }

    /**
     * @return The current global volume linear fraction (0.0 to 1.0).
     */
    public double getVolume() { return volume; }

    /** * Plays a one-shot sound effect directly from memory (RAM).
     * This is highly thread-safe. By generating a new {@code AudioInputStream} and {@code Clip}
     * on the fly from the cached byte array, the engine can play dozens of overlapping
     * explosion sounds without locking the thread or causing disk read latency.
     *
     * @param bytes  The raw audio data in memory.
     * @param format The decoding format of the audio data.
     */
    private void playOnce(byte[] bytes, AudioFormat format) {
        if (muted || bytes == null) return;
        try {
            AudioInputStream ais = new AudioInputStream(
                    new ByteArrayInputStream(bytes), format,
                    bytes.length / format.getFrameSize());
            Clip c = AudioSystem.getClip();
            c.open(ais);
            applyGain(c);

            c.addLineListener(e -> { if (e.getType() == LineEvent.Type.STOP) c.close(); });
            c.start();
        } catch (Exception e) {
            System.err.println("[Audio] Erreur playOnce : " + e.getMessage());
        }
    }

    /**
     * Applies the current linear volume setting to a specific audio Clip.
     * Because human hearing is logarithmic, this method converts the linear [0.0 - 1.0]
     * volume scale into Decibels (dB) before applying it to the Java Sound {@link FloatControl}.
     *
     * @param c The audio clip to modify.
     */
    private void applyGain(Clip c) {
        if (c == null) return;
        if (!c.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain = (FloatControl) c.getControl(FloatControl.Type.MASTER_GAIN);
        float dB = volume == 0f ? gain.getMinimum() : (float)(20.0 * Math.log10(volume));
        gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB)));
    }

    /**
     * Applies the master volume calculation to all continuously looping background clips.
     */
    private void applyVolume() {
        applyGain(ambianceClip);
        applyGain(nuclearAlarmClip);
    }

    /** * Attempts to load a WAV file directly into a ready-to-play {@link Clip}.
     * Best suited for long, looping sounds like background music.
     *
     * @param filename The name of the file to load.
     * @return The initialized Clip, or null if the file was missing or corrupted.
     */
    private Clip tryLoad(String filename) {
        File f = resolveFile(filename);
        if (f == null) { System.err.println("[Audio] Introuvable : " + filename); return null; }
        System.out.println("[Audio] Chargement : " + f.getAbsolutePath());
        try {
            AudioInputStream stream = AudioSystem.getAudioInputStream(f);
            Clip c = AudioSystem.getClip();
            c.open(stream);
            applyGain(c);
            return c;
        } catch (UnsupportedAudioFileException e) {
            System.err.println("[Audio] Format non supporté : " + filename);
        } catch (Exception e) {
            System.err.println("[Audio] Erreur : " + e.getMessage());
        }
        return null;
    }

    /** * Reads an entire WAV file from disk and caches its data in RAM as a byte array.
     *
     * @param filename The name of the file to read.
     * @return An Object array containing {byte[], AudioFormat}, or null if it fails.
     */
    private Object[] loadSoundBytes(String filename) {
        File f = resolveFile(filename);
        if (f == null) { System.err.println("[Audio] Introuvable : " + filename); return null; }
        try {
            AudioInputStream ais = AudioSystem.getAudioInputStream(f);
            AudioFormat fmt = ais.getFormat();
            byte[] bytes = ais.readAllBytes();
            return new Object[]{bytes, fmt};
        } catch (Exception e) {
            System.err.println("[Audio] Erreur chargement " + filename + " : " + e.getMessage());
            return null;
        }
    }

    /**
     * Heuristically searches for the specified audio file.
     * Because Java applications can be run from an IDE, a compiled JAR, or different
     * root directories, this method tries multiple relative paths to locate the asset safely.
     *
     * @param filename The name of the audio file.
     * @return A valid {@link File} object if found, otherwise null.
     */
    private static File resolveFile(String filename) {
        URL url = AudioManager.class.getResource("/audio/" + filename);
        if (url != null) { try { return new File(url.toURI()); } catch (Exception ignored) {} }
        String[] paths = {
                "../audio/" + filename,
                "audio/" + filename,
                "../../audio/" + filename,
                "Z:/2A/sae2026-s4-ajqmgabb/audio/" + filename
        };

        for (String path : paths) {
            File f = new File(path);
            if (f.exists()) return f;
        }
        return null;
    }
}