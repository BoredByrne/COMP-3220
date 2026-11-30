package com.jack.clinic.app;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class ClinicApp extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(
                ClinicApp.class.getResource("/com/jack/clinic/ui/HelloView.fxml"));
        Parent root = loader.load();
        stage.setTitle("Clinic Appointment Booking");
        stage.setScene(new Scene(root, 640, 400));
        stage.show();
    }
}