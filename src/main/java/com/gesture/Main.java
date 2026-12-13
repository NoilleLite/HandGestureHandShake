package com.gesture;

import javax.swing.*;
import com.gesture.PythonManager;

public class Main {
    public static void main(String[] args) {




        SwingUtilities.invokeLater(() -> {

            HandGestureRecognition app =
                    new HandGestureRecognition();

            app.setVisible(true);

        });




    }





}
