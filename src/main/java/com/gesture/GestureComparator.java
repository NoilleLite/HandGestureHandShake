
package com.gesture;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public class GestureComparator {

    private final ObjectMapper mapper = new ObjectMapper();

    /*
     * This is a calibration parameter, not a probability.
     * Adjust it after testing recordings of known matching
     * and non-matching gestures.
     */
    private final double similarityScale;

    public GestureComparator() {
        this(0.5);//previously .25
    }

    public GestureComparator(double similarityScale) {

        if (similarityScale <= 0) {
            throw new IllegalArgumentException(
                    "Similarity scale must be positive."
            );
        }

        this.similarityScale = similarityScale;
    }

    public GestureData loadRecording(Path file)
            throws IOException {

        return mapper.readValue(
                file.toFile(),
                GestureData.class
        );
    }

    public Comparison compare(
            GestureData first,
            GestureData second) {

        validateRecording(first);
        validateRecording(second);

        List<GestureData.Frame> framesA =
                first.getFrames();

        List<GestureData.Frame> framesB =
                second.getFrames();

        int n = framesA.size();
        int m = framesB.size();

        double[][] previous = new double[2][m + 1];

        for (int j = 0; j <= m; j++) {
            previous[0][j] = Double.POSITIVE_INFINITY;
        }

        previous[0][0] = 0.0;

        for (int i = 1; i <= n; i++) {

            double[] current = new double[m + 1];

            current[0] = Double.POSITIVE_INFINITY;

            for (int j = 1; j <= m; j++) {

                double cost = frameDistance(
                        framesA.get(i - 1),
                        framesB.get(j - 1)
                );

                double bestPrevious = Math.min(
                        previous[(i - 1) % 2][j],
                        Math.min(
                                current[j - 1],
                                previous[(i - 1) % 2][j - 1]
                        )
                );

                current[j] = cost + bestPrevious;
            }

            previous[i % 2] = current;
        }

        double totalCost = previous[n % 2][m];

        /*
         * Normalize by the approximate alignment path length.
         * This keeps the distance more comparable across
         * recordings with different frame counts.
         */
        double normalizedDistance =
                totalCost / (n + m);

        double similarity =
                100.0 * Math.exp(
                        -normalizedDistance / similarityScale
                );

        return new Comparison(
                normalizedDistance,
                similarity
        );
    }

    private double frameDistance(
            GestureData.Frame first,
            GestureData.Frame second) {

        double[][] a = normalize(first);
        double[][] b = normalize(second);

        double total = 0.0;

        for (int i = 0; i < 21; i++) {

            double dx = a[i][0] - b[i][0];
            double dy = a[i][1] - b[i][1];
            double dz = a[i][2] - b[i][2];

            total += Math.sqrt(
                    dx * dx + dy * dy + dz * dz
            );
        }

        return total / 21.0;
    }

    private double[][] normalize(
            GestureData.Frame frame) {

        List<GestureData.Landmark> landmarks =
                frame.getLandmarks();

        double[][] result = new double[21][3];

        GestureData.Landmark wrist = landmarks.get(0);
        GestureData.Landmark middleBase = landmarks.get(9);

        double dx = middleBase.getX() - wrist.getX();
        double dy = middleBase.getY() - wrist.getY();
        double dz = middleBase.getZ() - wrist.getZ();

        double scale = Math.sqrt(
                dx * dx + dy * dy + dz * dz
        );

        if (scale < 1e-8) {
            scale = 1.0;
        }

        boolean mirrorLeftHand =
                "Left".equalsIgnoreCase(frame.getHandedness());

        for (int i = 0; i < 21; i++) {

            GestureData.Landmark point = landmarks.get(i);

            double x = (point.getX() - wrist.getX()) / scale;
            double y = (point.getY() - wrist.getY()) / scale;
            double z = (point.getZ() - wrist.getZ()) / scale;

            // Mirror left hands into a common orientation.
            if (mirrorLeftHand) {
                x = -x;
            }

            result[i][0] = x;
            result[i][1] = y;
            result[i][2] = z;
        }

        return result;
    }

    private void validateRecording(GestureData data) {

        if (data == null ||
                data.getFrames() == null ||
                data.getFrames().isEmpty()) {

            throw new IllegalArgumentException(
                    "Recording is empty."
            );
        }

        for (GestureData.Frame frame : data.getFrames()) {

            if (frame == null ||
                    frame.getLandmarks() == null ||
                    frame.getLandmarks().size() != 21) {

                throw new IllegalArgumentException(
                        "Every frame must contain 21 landmarks."
                );
            }
        }
    }

    public static class Comparison {

        private final double distance;
        private final double similarityPercent;

        public Comparison(
                double distance,
                double similarityPercent) {

            this.distance = distance;
            this.similarityPercent = similarityPercent;
        }

        public double getDistance() {
            return distance;
        }

        public double getSimilarityPercent() {
            return similarityPercent;
        }
    }
}
