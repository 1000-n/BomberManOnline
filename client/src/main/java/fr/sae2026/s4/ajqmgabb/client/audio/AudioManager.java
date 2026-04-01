package fr.sae2026.s4.ajqmgabb.client.audio;

import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.net.URL;

/**
 * Singleton — tous les sons sont pré-chargés au lancement pour éviter
 * tout freeze pendant le jeu.
 *
 * Sons gérés :
 *  - Ambiance.wav       : boucle de fond (Clip en boucle)
 *  - Explosion.wav      : effets bombe (bytes réutilisés)
 *  - BigBoom.wav        : explosion nucléaire (bytes réutilisés)
 *  - win.wav            : victoire (bytes réutilisés)
 *  - Nuclear Alarm Siren.wav : sirène nucléaire (Clip en boucle pré-chargé)
 */
public class AudioManager {

    private static AudioManager instance;

    private Clip    ambianceClip;
    private Clip    nuclearAlarmClip;
    /** Référence au Clip de victoire en cours — pour pouvoir le stopper. */
    private Clip    currentWinClip;
    private boolean muted  = false;
    private float   volume = 0.5f;

    private byte[]      explosionBytes;
    private AudioFormat explosionFormat;

    private byte[]      bigBoomBytes;
    private AudioFormat bigBoomFormat;

    private byte[]      winBytes;
    private AudioFormat winFormat;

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

    public static AudioManager getInstance() {
        if (instance == null) instance = new AudioManager();
        return instance;
    }

    // -----------------------------------------------------------------------
    // API publique
    // -----------------------------------------------------------------------

    public void play() {
        if (ambianceClip == null || muted) return;
        ambianceClip.setFramePosition(0);
        ambianceClip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    public void pause() {
        if (ambianceClip != null && ambianceClip.isRunning()) ambianceClip.stop();
    }

    public void playExplosion() {
        playOnce(explosionBytes, explosionFormat);
    }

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

    public void stopWin() {
        if (currentWinClip != null) {
            currentWinClip.stop();
            currentWinClip.close();
            currentWinClip = null;
        }
    }

    /** Démarre la sirène nucléaire en boucle (déjà pré-chargée — instantané). */
    public void playNuclearAlarm() {
        if (muted || nuclearAlarmClip == null) return;
        if (nuclearAlarmClip.isRunning()) return;
        nuclearAlarmClip.setFramePosition(0);
        nuclearAlarmClip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    /** Coupe la sirène et joue BigBoom une fois. */
    public void stopNuclearAlarmAndPlayBigBoom() {
        if (nuclearAlarmClip != null) {
            nuclearAlarmClip.stop();
            nuclearAlarmClip.setFramePosition(0); // prêt pour une prochaine partie
        }
        playOnce(bigBoomBytes, bigBoomFormat);
    }

    public void stop() {
        if (ambianceClip     != null) { ambianceClip.stop(); }
        if (nuclearAlarmClip != null) { nuclearAlarmClip.stop(); }
        stopWin();
    }

    public void toggleMute() {
        muted = !muted;
        if (muted) pause();
        else if (ambianceClip != null && !ambianceClip.isRunning()) ambianceClip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    public boolean isMuted()  { return muted; }

    public void setVolume(double v) {
        volume = (float) Math.max(0.0, Math.min(1.0, v));
        applyGain(ambianceClip);
        applyGain(nuclearAlarmClip);
    }

    public double getVolume() { return volume; }

    // -----------------------------------------------------------------------
    // Utilitaires internes
    // -----------------------------------------------------------------------

    /** Joue un son en one-shot depuis des bytes pré-chargés. Thread-safe (nouveau Clip à chaque appel). */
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

    private void applyGain(Clip c) {
        if (c == null) return;
        if (!c.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain = (FloatControl) c.getControl(FloatControl.Type.MASTER_GAIN);
        float dB = volume == 0f ? gain.getMinimum() : (float)(20.0 * Math.log10(volume));
        gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB)));
    }

    private void applyVolume() {
        applyGain(ambianceClip);
        applyGain(nuclearAlarmClip);
    }

    /** Charge un fichier WAV dans un Clip (pour sons en boucle). */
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

    /** Charge un fichier WAV en bytes. Retourne {byte[], AudioFormat} ou null si échec. */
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
