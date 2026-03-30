package fr.sae2026.s4.ajqmggbb.common.dto;

public class PlayerUpdateDTO implements NetworkMessage {
    private static final long serialVersionUID = 1L;

    private final int id;
    private final double x;
    private final double y;


    public PlayerUpdateDTO(int id, double x, double y) {
        this.id = id;
        this.x = x;
        this.y = y;
    }

    @Override
    public int getType() {
        return 2;
    }

    // Getters
    public int getId() { return id; }
    public double getX() { return x; }
    public double getY() { return y; }
}