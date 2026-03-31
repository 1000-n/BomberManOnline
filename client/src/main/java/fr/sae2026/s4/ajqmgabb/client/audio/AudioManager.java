package fr.sae2026.s4.ajqmgabb.client.audio;

import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.net.URL;

/**
 * Singleton — musique d'ambiance en boucle via javax.sound.sampled.
 * Supporte les fichiers WAV, AIFF, AU nativement.
 */
public class AudioManager {

    private static AudioManager instance;

    private Clip        clip;
    private MediaPlayer winPlayer;
    private boolean     muted  = false;
    private float       volume = 0.5f;

    /** Données brutes de Explosion.wav chargées une fois, réutilisées pour chaque son. */
    private byte[]      explosionBytes;
    private AudioFormat explosionFormat;

    private AudioManager() {
        System.out.println("[Audio] Workdir : " + new File(".").getAbsolutePath());

        clip = tryLoad("Ambiance.wav");
        if (clip == null) clip = tryLoad("Ambiance.mp3");
        if (clip == null) System.err.println("[Audio] Aucun fichier audio trouvé/lisible.");

        loadExplosionBytes("Explosion.wav");
    }

    private void loadExplosionBytes(String filename) {
        File f = resolveFile(filename);
        if (f == null) { System.err.println("[Audio] Introuvable : " + filename); return; }
        try {
            AudioInputStream ais = AudioSystem.getAudioInputStream(f);
            explosionFormat = ais.getFormat();
            explosionBytes  = ais.readAllBytes();
        } catch (Exception e) {
            System.err.println("[Audio] Erreur chargement " + filename + " : " + e.getMessage());
        }
    }

    public static AudioManager getInstance() {
        if (instance == null) instance = new AudioManager();
        return instance;
    }

    public void play() {
        if (clip == null || muted) return;
        clip.setFramePosition(0);
        clip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    public void pause() {
        if (clip != null && clip.isRunning()) clip.stop();
    }

    /** Arrête la musique d'ambiance et joue win.wav une seule fois. */
    public void playWin() {
        if (clip != null) clip.stop();
        File f = resolveFile("win.wav");
        if (f == null) { System.err.println("[Audio] win.wav introuvable"); return; }
        try {
            winPlayer = new MediaPlayer(new Media(f.toURI().toString()));
            winPlayer.setVolume(volume);
            if (!muted) winPlayer.play();
        } catch (Exception e) {
            System.err.println("[Audio] Erreur win.wav : " + e.getMessage());
        }
    }

    /**
     * Crée un nouveau Clip à chaque appel pour permettre la superposition :
     * plusieurs bombes posées rapidement jouent chacune leur son en entier.
     * Le Clip se ferme automatiquement dès qu'il a fini de jouer.
     */
    public void playExplosion() {
        if (muted || explosionBytes == null) return;
        try {
            AudioInputStream ais = new AudioInputStream(
                new ByteArrayInputStream(explosionBytes),
                explosionFormat,
                explosionBytes.length / explosionFormat.getFrameSize()
            );
            Clip c = AudioSystem.getClip();
            c.open(ais);
            if (c.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gain = (FloatControl) c.getControl(FloatControl.Type.MASTER_GAIN);
                float dB = volume == 0f ? gain.getMinimum() : (float)(20.0 * Math.log10(volume));
                gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB)));
            }
            c.addLineListener(e -> { if (e.getType() == LineEvent.Type.STOP) c.close(); });
            c.start();
        } catch (Exception e) {
            System.err.println("[Audio] Erreur playExplosion : " + e.getMessage());
        }
    }

    /** Arrête uniquement la musique de victoire (sans toucher à l'ambiance). */
    public void stopWin() {
        if (winPlayer != null) { winPlayer.stop(); winPlayer.dispose(); winPlayer = null; }
    }

    public void stop() {
        if (clip != null) { clip.stop(); clip.close(); }
        if (winPlayer != null) { winPlayer.stop(); winPlayer.dispose(); winPlayer = null; }
    }

    public void toggleMute() {
        muted = !muted;
        if (muted) pause();
        else if (clip != null && !clip.isRunning()) clip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    public boolean isMuted() { return muted; }

    public void setVolume(double v) {
        volume = (float) Math.max(0.0, Math.min(1.0, v));
        applyVolume();
    }

    public double getVolume() { return volume; }

    // -----------------------------------------------------------------------

    private void applyVolume() {
        if (clip == null) return;
        if (!clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        float dB = volume == 0f ? gain.getMinimum() : (float)(20.0 * Math.log10(volume));
        gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB)));
    }

    private Clip tryLoad(String filename) {
        File f = resolveFile(filename);
        if (f == null) { System.err.println("[Audio] Introuvable : " + filename); return null; }
        System.out.println("[Audio] Chargement : " + f.getAbsolutePath());
        try {
            AudioInputStream stream = AudioSystem.getAudioInputStream(f);
            Clip c = AudioSystem.getClip();
            c.open(stream);
            // Appliquer le volume initial après ouverture
            if (c.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gain = (FloatControl) c.getControl(FloatControl.Type.MASTER_GAIN);
                float dB = volume == 0f ? gain.getMinimum() : (float)(20.0 * Math.log10(volume));
                gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB)));
            }
            return c;
        } catch (UnsupportedAudioFileException e) {
            System.err.println("[Audio] Format non supporté : " + filename);
            return null;
        } catch (Exception e) {
            System.err.println("[Audio] Erreur : " + e.getMessage());
            return null;
        }
    }

    private static File resolveFile(String filename) {
        // 1. Classpath (build Maven)
        URL url = AudioManager.class.getResource("/audio/" + filename);
        if (url != null) { try { return new File(url.toURI()); } catch (Exception ignored) {} }

        // 2-5. Chemins filesystem selon le workdir IntelliJ (module ou racine projet)
        String[] paths = {
            "../audio/" + filename,           // workdir = client/
            "audio/" + filename,              // workdir = racine projet
            "../../audio/" + filename,        // workdir = client/target/
            "Z:/2A/sae2026-s4-ajqmgabb/audio/" + filename  // chemin absolu de secours
        };
        for (String path : paths) {
            File f = new File(path);
            if (f.exists()) return f;
        }
        return null;
    }
}
