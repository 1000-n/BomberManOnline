module fr.sae2026.s4.ajqmgabb.client {
    requires fr.sae2026.s4.ajqmgabb.common;
    requires javafx.controls;
    requires javafx.fxml;

    opens fr.sae2026.s4.ajqmgabb.client to javafx.fxml;
    exports fr.sae2026.s4.ajqmgabb.client;
}
