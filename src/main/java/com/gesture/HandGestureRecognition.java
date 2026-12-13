package com.gesture;

import javax.swing.*;
import java.awt.*;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.File;

public class HandGestureRecognition extends JFrame {

    private JLabel titleLabel;
    private JLabel gestureLabel;
    private JLabel statusLabel;

    private JButton startButton;
    private JButton stopButton;

    private Process process;
    private Thread detectorThread;

    private volatile boolean running = false;

    public HandGestureRecognition() {

        setTitle("MediaPipe Hand Gesture Recognition");

        setSize(700, 400);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        setLocationRelativeTo(null);

        setLayout(new BorderLayout(15, 15));

        getContentPane().setBackground(
                new Color(30, 30, 40)
        );

        // Application title.
        titleLabel = new JLabel(
                "HAND GESTURE RECOGNITION",
                SwingConstants.CENTER
        );

        titleLabel.setFont(
                new Font("Arial", Font.BOLD, 25)
        );

        titleLabel.setForeground(Color.WHITE);

        add(titleLabel, BorderLayout.NORTH);

        // Gesture display.
        gestureLabel = new JLabel(
                "Waiting for camera...",
                SwingConstants.CENTER
        );

        gestureLabel.setFont(
                new Font("Arial", Font.BOLD, 30)
        );

        gestureLabel.setForeground(
                new Color(0, 220, 150)
        );

        add(gestureLabel, BorderLayout.CENTER);

        // Bottom controls.
        JPanel bottomPanel = new JPanel();

        bottomPanel.setBackground(
                new Color(30, 30, 40)
        );

        startButton = new JButton("START CAMERA");

        stopButton = new JButton("STOP CAMERA");

        statusLabel = new JLabel("Status: Stopped");

        statusLabel.setForeground(Color.WHITE);

        startButton.addActionListener(
                e -> startDetection()
        );

        stopButton.addActionListener(
                e -> stopDetection()
        );

        bottomPanel.add(startButton);
        bottomPanel.add(stopButton);

        add(bottomPanel, BorderLayout.SOUTH);

        JPanel statusPanel = new JPanel();

        statusPanel.setBackground(
                new Color(30, 30, 40)
        );

        statusPanel.add(statusLabel);

        add(statusPanel, BorderLayout.PAGE_END);

        stopButton.setEnabled(false);

    }


    private void startDetection() {

        if (running) {
            return;
        }

        running = true;

        startButton.setEnabled(false);
        stopButton.setEnabled(true);

        statusLabel.setText("Status: Setting up MediaPipe...");

        gestureLabel.setText("Initializing...");

        detectorThread = new Thread(() -> {

            try {

                // Automatically configure Python and install dependencies.
                PythonManager.setup();

                // Start the MediaPipe hand detection engine.
                process = PythonManager.startDetector();

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream())
                );

                String line;

                while (running && (line = reader.readLine()) != null) {

                    final String output = line;

                    SwingUtilities.invokeLater(() -> {

                        if (output.startsWith("GESTURE:")) {

                            String gesture = output.substring(8);

                            gestureLabel.setText(
                                    "<html><center>" +
                                            gesture.replace(" | ", "<br>") +
                                            "</center></html>"
                            );

                            statusLabel.setText("Status: Tracking hands");

                        } else if (output.startsWith("READY")) {

                            statusLabel.setText("Status: Camera connected");

                        } else if (output.startsWith("ERROR:")) {

                            statusLabel.setText(output);
                        }
                    });
                }

                process.waitFor();

            } catch (Exception error) {

                SwingUtilities.invokeLater(() -> {

                    statusLabel.setText("Error: " + error.getMessage());

                    gestureLabel.setText("Detection failed");

                });

            } finally {

                running = false;

                SwingUtilities.invokeLater(() -> {

                    startButton.setEnabled(true);
                    stopButton.setEnabled(false);

                    statusLabel.setText("Status: Stopped");

                });
            }

        });

        detectorThread.start();
    }
    private void stopDetection() {

        running = false;

        if (process != null && process.isAlive()) {
            process.destroy();

            try {
                if (!process.waitFor(2,
                        java.util.concurrent.TimeUnit.SECONDS)) {
                    process.destroyForcibly();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                process.destroyForcibly();
            }
        }

        gestureLabel.setText("Detection stopped");

        statusLabel.setText("Status: Stopped");

        startButton.setEnabled(true);
        stopButton.setEnabled(false);
    }

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            HandGestureRecognition app =
                    new HandGestureRecognition();

            app.setVisible(true);

        });
    }
}
