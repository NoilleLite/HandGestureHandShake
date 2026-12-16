package com.gesture;

import javax.swing.*;
import java.awt.*;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.File;


import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gesture.LockKey.HandshakeData;
import com.gesture.LockKey.HandshakeLockKey;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import java.io.File;
import java.util.Queue;



public class HandGestureRecognition extends JFrame {

    private JLabel titleLabel;
    private JLabel gestureLabel;
    private JLabel statusLabel;

    private JButton startButton;
    private JButton stopButton;

    private Process process;
    private Thread detectorThread;


    private final ObjectMapper jsonMapper = new ObjectMapper();

    private final GestureRecorder gestureRecorder =
            new GestureRecorder();

    private final GestureComparator gestureComparator =
            new GestureComparator();


    private volatile boolean running = false;

    private HandshakeLockKey handshakeLockKey = new HandshakeLockKey();
    private HandshakeData savedLock;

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
        //lock and key panel
        JPanel handShakePanel = new JPanel();


        // Bottom controls.
        JPanel bottomPanel = new JPanel();

        bottomPanel.setBackground(
                new Color(30, 30, 40)
        );

        //button panel
        JPanel buttonPanel = new JPanel();

        bottomPanel.setBackground(
                new Color(30, 30, 40)
        );

        //buttons

        //handshake lock key buttons
        JButton createLockButton = new JButton("Create A Handshake Lock");
        createLockButton.addActionListener(e -> createLock());
        JButton unlockButton = new JButton("Unlock A Handshake Lock");
        unlockButton.addActionListener(e -> unlockLock());


        JButton compareButton = new JButton("Compare Saved Gestures");

        compareButton.addActionListener(e -> compareSavedGestures());



        JButton recordButton = new JButton("Record Gesture");

        recordButton.addActionListener(e -> {

            String name = JOptionPane.showInputDialog(
                    this,
                    "Enter a name for this gesture:"
            );

            if (name != null && !name.isBlank()) {
                startGestureRecording(name);
            }
        });

        JButton stopRecordButton = new JButton("Stop Recording");

        stopRecordButton.addActionListener(e -> {
            stopGestureRecording();
        });


        startButton = new JButton("START CAMERA");

        stopButton = new JButton("STOP CAMERA");

        startButton.addActionListener(
                e -> startDetection()
        );

        stopButton.addActionListener(
                e -> stopDetection()
        );

        bottomPanel.add(startButton);
        bottomPanel.add(stopButton);

        buttonPanel.add(recordButton);
        buttonPanel.add(stopRecordButton);
        buttonPanel.add(compareButton);

        handShakePanel.add(createLockButton);
        handShakePanel.add(unlockButton);

        // Status label
        statusLabel = new JLabel("Ready");
        statusLabel.setForeground(Color.WHITE);


        // Status panel
        JPanel statusPanel = new JPanel(
                new FlowLayout(FlowLayout.CENTER)
        );
        statusPanel.setBackground(
                new Color(30, 30, 40)
        );


        statusPanel.add(statusLabel);

    // Combine panels
        bottomPanel.add(buttonPanel, BorderLayout.CENTER);
        bottomPanel.add(statusPanel, BorderLayout.SOUTH);
        bottomPanel.add(handShakePanel, BorderLayout.NORTH);

    // Add ONE bottom panel to the main window
        add(bottomPanel, BorderLayout.SOUTH);

        //add HandShake panel




        stopButton.setEnabled(false);

        // some extra swing things so componenets display
        pack();
        setMinimumSize(new Dimension(800, 600));
        setLocationRelativeTo(null);
        setVisible(true);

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

                        if (line.startsWith("LANDMARKS:")) {

                            String json = line.substring("LANDMARKS:".length());

                            processLandmarkMessage(json);

                        } else if (line.startsWith("GESTURE:")) {

                            String gesture = line.substring("GESTURE:".length());

                            // Update your existing gesture display here.
                            // If this is a Swing label, use SwingUtilities.invokeLater().
                        } else {

                            System.out.println("Python: " + line);
                        }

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


    private void processLandmarkMessage(String message) {

        try {
            JsonNode root = jsonMapper.readTree(message);

            String handedness = root.has("handedness")
                    ? root.get("handedness").asText()
                    : "Unknown";

            JsonNode landmarkArray = root.get("landmarks");

            if (landmarkArray == null ||
                    !landmarkArray.isArray() ||
                    landmarkArray.size() != 21) {
                return;
            }

            List<GestureData.Landmark> landmarks =
                    new ArrayList<>();

            for (JsonNode point : landmarkArray) {

                landmarks.add(
                        new GestureData.Landmark(
                                point.get("x").asDouble(),
                                point.get("y").asDouble(),
                                point.get("z").asDouble()
                        )
                );
            }

            gestureRecorder.addFrame(landmarks, handedness);

        } catch (Exception e) {
            System.err.println(
                    "Could not process landmark message: "
                            + e.getMessage()
            );
        }
    }


    private void startGestureRecording(String name) {

        try {

            gestureRecorder.startRecording(name);

            statusLabel.setText("Recording: " + name);

        } catch (Exception e) {

            statusLabel.setText(
                    "Recording error: " + e.getMessage()
            );
        }
    }

    private void stopGestureRecording() {

        try {

            GestureData saved = gestureRecorder.stopRecording();

            statusLabel.setText(
                    "Saved " + saved.getName()
                            + " (" + saved.getFrames().size()
                            + " frames)"
            );

        } catch (Exception e) {

            statusLabel.setText(
                    "Could not save: " + e.getMessage()
            );
        }

    }






    private void compareSavedGestures() {

        JFileChooser chooser = new JFileChooser(
                new File("data/recordings")
        );

        chooser.setDialogTitle("Select the FIRST gesture recording");

        int firstResult = chooser.showOpenDialog(this);

        if (firstResult != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File firstFile = chooser.getSelectedFile();

        chooser.setDialogTitle("Select the SECOND gesture recording");

        int secondResult = chooser.showOpenDialog(this);

        if (secondResult != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File secondFile = chooser.getSelectedFile();

        try {

            GestureData first =
                    gestureComparator.loadRecording(
                            firstFile.toPath()
                    );

            GestureData second =
                    gestureComparator.loadRecording(
                            secondFile.toPath()
                    );

            GestureComparator.Comparison comparison =
                    gestureComparator.compare(first, second);

            String result = String.format(
                    "Gesture Comparison\n\n"
                            + "First: %s\n"
                            + "Second: %s\n\n"
                            + "Similarity: %.2f%%\n"
                            + "Distance: %.5f",
                    first.getName(),
                    second.getName(),
                    comparison.getSimilarityPercent(),
                    comparison.getDistance()
            );

            JOptionPane.showMessageDialog(
                    this,
                    result,
                    "Comparison Results",
                    JOptionPane.INFORMATION_MESSAGE
            );

        } catch (Exception e) {

            JOptionPane.showMessageDialog(
                    this,
                    "Comparison failed: " + e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void createLock(){
         savedLock = handshakeLockKey.createHandshakeLock();
    }
    private void unlockLock(){

        handshakeLockKey.unlockHandshakeLock(new HandshakeData(savedLock));
    }




    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            HandGestureRecognition app =
                    new HandGestureRecognition();

            app.setVisible(true);

        });
    }
}
