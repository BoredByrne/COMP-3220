package com.jack.clinic.ui;

import javafx.fxml.FXML;
import javafx.scene.control.Label;

public class HelloController {

    @FXML
    private Label messageLabel;

    @FXML
    private void handleClick() {
        messageLabel.setText("Button clicked: FXML and the controller are connected.");
    }
}