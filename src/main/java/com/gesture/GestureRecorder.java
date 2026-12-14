
package com.gesture;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class GestureRecorder {

    private final ObjectMapper mapper;
    private final Path recordingDirectory;

    private final List<GestureData.Frame> frames =
            new ArrayList<>();

    private boolean recording = false;
    private String recordingName;
    private long recordingStartTime;

    public GestureRecorder() {
        this(Paths.get("data", "recordings"));
    }

    public GestureRecorder(Path recordingDirectory) {
        this.recordingDirectory = recordingDirectory;

        this.mapper = new ObjectMapper()
                .enable(SerializationFeature.INDENT_OUTPUT);
    }

    public synchronized void startRecording(String name) {

        if (recording) {
            throw new IllegalStateException(
                    "A recording is already in progress."
            );
        }

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Recording name cannot be empty."
            );
        }

        frames.clear();

        recordingName = name.trim();
        recordingStartTime = System.currentTimeMillis();
        recording = true;

        System.out.println("Recording started: " + recordingName);
    }

    public synchronized void addFrame(
            List<GestureData.Landmark> landmarks,
            String handedness) {

        if (!recording || landmarks == null) {
            return;
        }

        if (landmarks.size() != 21) {
            return;
        }

        List<GestureData.Landmark> copiedLandmarks =
                new ArrayList<>();

        for (GestureData.Landmark landmark : landmarks) {

            copiedLandmarks.add(
                    new GestureData.Landmark(
                            landmark.getX(),
                            landmark.getY(),
                            landmark.getZ()
                    )
            );
        }

        long elapsedTime =
                System.currentTimeMillis() - recordingStartTime;

        GestureData.Frame frame =
                new GestureData.Frame(
                        elapsedTime,
                        handedness,
                        copiedLandmarks
                );

        frames.add(frame);
    }

    public synchronized GestureData stopRecording()
            throws IOException {

        if (!recording) {
            throw new IllegalStateException(
                    "No recording is currently active."
            );
        }

        recording = false;

        if (frames.isEmpty()) {
            throw new IllegalStateException(
                    "No hand landmarks were captured."
            );
        }

        GestureData data = new GestureData(
                recordingName,
                System.currentTimeMillis(),
                new ArrayList<>(frames)
        );

        Files.createDirectories(recordingDirectory);

        String safeName = recordingName
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9_-]+", "_")
                .replaceAll("^_+|_+$", "");

        if (safeName.isBlank()) {
            safeName = "gesture";
        }

        String filename = safeName + "_"
                + System.currentTimeMillis() + ".json";

        Path outputFile = recordingDirectory.resolve(filename);

        mapper.writeValue(outputFile.toFile(), data);

        System.out.println(
                "Recording saved: " + outputFile.toAbsolutePath()
        );

        return data;
    }

    public synchronized boolean isRecording() {
        return recording;
    }

    public synchronized int getFrameCount() {
        return frames.size();
    }
}
