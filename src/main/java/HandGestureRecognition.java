import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;
import org.opencv.videoio.VideoCapture;
import org.opencv.highgui.HighGui;

import java.util.ArrayList;
import java.util.List;

public class HandGestureRecognition {

    static {
        nu.pattern.OpenCV.loadLocally();
    }

    private static String recognizeGesture(
            MatOfPoint contour,
            MatOfInt hull) {

        MatOfInt4 defects = new MatOfInt4();

        Imgproc.convexityDefects(contour, hull, defects);

        int fingerCount = 0;

        int[] defectArray = defects.toArray();
        Point[] points = contour.toArray();

        for (int i = 0; i < defectArray.length; i += 4) {

            int startIndex = defectArray[i];
            int endIndex = defectArray[i + 1];
            int farIndex = defectArray[i + 2];

            double depth = defectArray[i + 3] / 256.0;

            Point start = points[startIndex];
            Point end = points[endIndex];
            Point far = points[farIndex];

            double a = distance(start, end);
            double b = distance(start, far);
            double c = distance(end, far);

            if (b == 0 || c == 0) {
                continue;
            }

            double angle = Math.acos(
                    Math.max(-1, Math.min(1,
                            (b * b + c * c - a * a) / (2 * b * c)))
            );

            angle = Math.toDegrees(angle);

            if (angle < 90 && depth > 15) {
                fingerCount++;
            }
        }

        defects.release();

        // Convexity defects indicate gaps between fingers.
        // Add one to estimate the total number of fingers.
        fingerCount = Math.min(fingerCount + 1, 5);

        switch (fingerCount) {
            case 1:
                return "ONE FINGER";
            case 2:
                return "PEACE SIGN / TWO FINGERS";
            case 3:
                return "THREE FINGERS";
            case 4:
                return "FOUR FINGERS";
            case 5:
                return "OPEN PALM";
            default:
                return "FIST";
        }
    }

    private static double distance(Point p1, Point p2) {
        return Math.sqrt(
                Math.pow(p1.x - p2.x, 2) +
                        Math.pow(p1.y - p2.y, 2)
        );
    }

    public static void main(String[] args) {

        VideoCapture camera = new VideoCapture(0);

        if (!camera.isOpened()) {
            System.out.println("Cannot access webcam!");
            return;
        }

        Mat frame = new Mat();
        Mat ycrcb = new Mat();
        Mat mask = new Mat();
        Mat hierarchy = new Mat();

        Mat kernel = Imgproc.getStructuringElement(
                Imgproc.MORPH_ELLIPSE,
                new Size(5, 5)
        );

        System.out.println("Hand Gesture Recognition Started");
        System.out.println("Press ESC to exit.");

        while (camera.read(frame)) {

            if (frame.empty()) {
                continue;
            }

            // Mirror camera image.
            Core.flip(frame, frame, 1);

            // Convert image to YCrCb color space.
            Imgproc.cvtColor(
                    frame,
                    ycrcb,
                    Imgproc.COLOR_BGR2YCrCb
            );

            // Skin color segmentation.
            Core.inRange(
                    ycrcb,
                    new Scalar(0, 133, 77),
                    new Scalar(255, 173, 127),
                    mask
            );

            // Remove noise.
            Imgproc.erode(mask, mask, kernel);
            Imgproc.dilate(mask, mask, kernel);
            Imgproc.GaussianBlur(
                    mask,
                    mask,
                    new Size(7, 7),
                    0
            );

            // Find hand contours.
            List<MatOfPoint> contours = new ArrayList<>();

            Imgproc.findContours(
                    mask,
                    contours,
                    hierarchy,
                    Imgproc.RETR_EXTERNAL,
                    Imgproc.CHAIN_APPROX_SIMPLE
            );

            String gesture = "NO HAND DETECTED";

            MatOfPoint largestContour = null;
            double maxArea = 0;

            for (MatOfPoint contour : contours) {

                double area = Imgproc.contourArea(contour);

                if (area > maxArea) {
                    maxArea = area;
                    largestContour = contour;
                }
            }

            // Ignore small objects.
            if (largestContour != null && maxArea > 3000) {

                MatOfInt hull = new MatOfInt();

                Imgproc.convexHull(
                        largestContour,
                        hull
                );

                gesture = recognizeGesture(
                        largestContour,
                        hull
                );

                // Draw detected hand contour.
                List<MatOfPoint> handContours = new ArrayList<>();
                handContours.add(largestContour);

                Imgproc.drawContours(
                        frame,
                        handContours,
                        -1,
                        new Scalar(0, 255, 0),
                        3
                );

                hull.release();
            }

            // Display recognized gesture.
            Imgproc.putText(
                    frame,
                    "Gesture: " + gesture,
                    new Point(30, 50),
                    Imgproc.FONT_HERSHEY_SIMPLEX,
                    1,
                    new Scalar(0, 0, 255),
                    3
            );

            HighGui.imshow(
                    "Hand Gesture Recognition",
                    frame
            );

            HighGui.imshow(
                    "Hand Detection Mask",
                    mask
            );

            int key = HighGui.waitKey(20);

            if (key == 27) {
                break;
            }

            for (MatOfPoint contour : contours) {
                contour.release();
            }
        }

        camera.release();
        frame.release();
        ycrcb.release();
        mask.release();
        hierarchy.release();
        kernel.release();

        HighGui.destroyAllWindows();

        System.out.println("Application closed.");
    }
}
