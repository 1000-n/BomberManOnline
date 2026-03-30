package fr.sae2026.s4.ajqmgabb.common.serializer;

import fr.sae2026.s4.ajqmgabb.common.dto.NetworkMessage;
import fr.sae2026.s4.ajqmgabb.common.dto.PlayerInitDTO;
import fr.sae2026.s4.ajqmgabb.common.dto.PlayerUpdateDTO;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;

/**
 * Fichier de test manuel du serialiseur binaire.
 * Lancer avec : mvn exec:java -pl common -Dexec.mainClass="fr.sae2026.s4.ajqmgabb.common.serializer.TestSerializer"
 */
public class TestSerializer {

    public static void main(String[] args) {
        int ok = 0;
        int fail = 0;

        // --- Test 1 : PlayerInitDTO round-trip ---
        try {
            PlayerInitDTO original = new PlayerInitDTO(42, "Alice", 3, 1.5, 2.75, 100);

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            MessageSerializer.serialize(original, new DataOutputStream(baos));

            byte[] bytes = baos.toByteArray();
            System.out.println("[Test 1] Octets produits : " + bytes.length + " (attendu : 1+4+7+4+8+8+4 = 36)");

            NetworkMessage decoded = MessageSerializer.deserialize(new DataInputStream(new ByteArrayInputStream(bytes)));

            if (!(decoded instanceof PlayerInitDTO r)) {
                System.out.println("[Test 1] ECHEC — mauvais type retourné");
                fail++;
            } else if (r.getId() == 42
                    && r.getPseudo().equals("Alice")
                    && r.getSkinId() == 3
                    && r.getInitialX() == 1.5
                    && r.getInitialY() == 2.75
                    && r.getInitialHealth() == 100) {
                System.out.println("[Test 1] OK — PlayerInitDTO round-trip correct");
                ok++;
            } else {
                System.out.printf("[Test 1] ECHEC — valeurs incorrectes : id=%d pseudo=%s skinId=%d x=%.2f y=%.2f hp=%d%n",
                        r.getId(), r.getPseudo(), r.getSkinId(), r.getInitialX(), r.getInitialY(), r.getInitialHealth());
                fail++;
            }
        } catch (Exception e) {
            System.out.println("[Test 1] ECHEC — exception : " + e.getMessage());
            fail++;
        }

        // --- Test 2 : PlayerUpdateDTO round-trip ---
        try {
            PlayerUpdateDTO original = new PlayerUpdateDTO(7, 10.0, -3.5);

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            MessageSerializer.serialize(original, new DataOutputStream(baos));

            byte[] bytes = baos.toByteArray();
            System.out.println("[Test 2] Octets produits : " + bytes.length + " (attendu : 1+4+8+8 = 21)");

            NetworkMessage decoded = MessageSerializer.deserialize(new DataInputStream(new ByteArrayInputStream(bytes)));

            if (!(decoded instanceof PlayerUpdateDTO r)) {
                System.out.println("[Test 2] ECHEC — mauvais type retourné");
                fail++;
            } else if (r.getId() == 7 && r.getX() == 10.0 && r.getY() == -3.5) {
                System.out.println("[Test 2] OK — PlayerUpdateDTO round-trip correct");
                ok++;
            } else {
                System.out.printf("[Test 2] ECHEC — valeurs incorrectes : id=%d x=%.2f y=%.2f%n",
                        r.getId(), r.getX(), r.getY());
                fail++;
            }
        } catch (Exception e) {
            System.out.println("[Test 2] ECHEC — exception : " + e.getMessage());
            fail++;
        }

        // --- Test 3 : le premier octet du flux est bien le type ---
        try {
            PlayerInitDTO dto = new PlayerInitDTO(1, "X", 0, 0, 0, 0);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            MessageSerializer.serialize(dto, new DataOutputStream(baos));
            byte firstByte = baos.toByteArray()[0];

            if (firstByte == 1) {
                System.out.println("[Test 3] OK — premier octet == 1 (type PlayerInitDTO)");
                ok++;
            } else {
                System.out.println("[Test 3] ECHEC — premier octet attendu 1, obtenu " + firstByte);
                fail++;
            }
        } catch (Exception e) {
            System.out.println("[Test 3] ECHEC — exception : " + e.getMessage());
            fail++;
        }

        // --- Test 4 : type inconnu lève bien une IOException ---
        try {
            byte[] badMessage = new byte[]{99};
            MessageSerializer.deserialize(new DataInputStream(new ByteArrayInputStream(badMessage)));
            System.out.println("[Test 4] ECHEC — aucune exception levée pour type inconnu");
            fail++;
        } catch (java.io.IOException e) {
            System.out.println("[Test 4] OK — IOException levée pour type inconnu : " + e.getMessage());
            ok++;
        } catch (Exception e) {
            System.out.println("[Test 4] ECHEC — mauvaise exception : " + e.getClass().getSimpleName());
            fail++;
        }

        // --- Bilan ---
        System.out.println();
        System.out.println("Résultat : " + ok + " OK, " + fail + " ECHEC");
    }
}
