
package com.gesture;

import java.util.List;

public class GestureData {

    private String name;
    private long createdAt;
    private List<Frame> frames;

    // Required by Jackson
    public GestureData() {
    }

    public GestureData(String name, long createdAt, List<Frame> frames) {
        this.name = name;
        this.createdAt = createdAt;
        this.frames = frames;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public List<Frame> getFrames() {
        return frames;
    }

    public void setFrames(List<Frame> frames) {
        this.frames = frames;
    }

    public static class Frame {

        private long timestamp;
        private String handedness;
        private List<Landmark> landmarks;

        public Frame() {
        }

        public Frame(long timestamp, String handedness,
                     List<Landmark> landmarks) {
            this.timestamp = timestamp;
            this.handedness = handedness;
            this.landmarks = landmarks;
        }

        public long getTimestamp() {
            return timestamp;
        }

        public void setTimestamp(long timestamp) {
            this.timestamp = timestamp;
        }

        public String getHandedness() {
            return handedness;
        }

        public void setHandedness(String handedness) {
            this.handedness = handedness;
        }

        public List<Landmark> getLandmarks() {
            return landmarks;
        }

        public void setLandmarks(List<Landmark> landmarks) {
            this.landmarks = landmarks;
        }
    }

    public static class Landmark {

        private double x;
        private double y;
        private double z;

        public Landmark() {
        }

        public Landmark(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public double getX() {
            return x;
        }

        public void setX(double x) {
            this.x = x;
        }

        public double getY() {
            return y;
        }

        public void setY(double y) {
            this.y = y;
        }

        public double getZ() {
            return z;
        }

        public void setZ(double z) {
            this.z = z;
        }
    }
}
