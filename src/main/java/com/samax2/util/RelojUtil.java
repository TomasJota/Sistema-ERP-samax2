package com.samax2.util;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.control.Label;
import javafx.util.Duration;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class RelojUtil {

    public static Timeline iniciarReloj(Label labelFechaHora) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy | hh:mm:ss a");
        Timeline clock = new Timeline(
            new KeyFrame(Duration.ZERO, e -> labelFechaHora.setText(LocalDateTime.now().format(formatter))),
            new KeyFrame(Duration.seconds(1))
        );
        clock.setCycleCount(Timeline.INDEFINITE);
        clock.play();
        return clock;
    }
}
