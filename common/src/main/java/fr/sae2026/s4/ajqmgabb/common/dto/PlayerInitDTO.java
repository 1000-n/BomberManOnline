package fr.sae2026.s4.ajqmgabb.common.dto;


public class PlayerInitDTO implements NetworkMessage {
    private static final long serialVersionUID = 1L;

    private final int id;
    private final String pseudo;
    private final int skinId;
    private final double initialX;
    private final double initialY;
    private final int initialHealth;

    public PlayerInitDTO(int id, String pseudo, int skinId, double initialX, double initialY, int initialHealth) {
        this.id = id;
        this.pseudo = pseudo;
        this.skinId = skinId;
        this.initialX = initialX;
        this.initialY = initialY;
        this.initialHealth = initialHealth;
    }

    @Override
    public int getType() {
        return 1;
    }

    // Getters
    public int getId() { return id; }
    public String getPseudo() { return pseudo; }
    public int getSkinId() { return skinId; }
    public double getInitialX() { return initialX; }
    public double getInitialY() { return initialY; }
    public int getInitialHealth() { return initialHealth; }
}