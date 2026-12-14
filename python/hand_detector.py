
import cv2
import mediapipe as mp
import numpy as np
import time
import sys
import os

from mediapipe.tasks import python
from mediapipe.tasks.python import vision

import json
import time


MODEL_PATH = os.path.join(
    os.path.dirname(__file__),
    "..",
    "models",
    "hand_landmarker.task"
)

BaseOptions = python.BaseOptions
HandLandmarker = vision.HandLandmarker
HandLandmarkerOptions = vision.HandLandmarkerOptions
RunningMode = vision.RunningMode

options = HandLandmarkerOptions(
    base_options=BaseOptions(model_asset_path=MODEL_PATH),
    running_mode=RunningMode.VIDEO,
    num_hands=2,
    min_hand_detection_confidence=0.5,
    min_hand_presence_confidence=0.5,
    min_tracking_confidence=0.5
)

CONNECTIONS = [
    (0, 1), (1, 2), (2, 3), (3, 4),
    (0, 5), (5, 6), (6, 7), (7, 8),
    (5, 9), (9, 10), (10, 11), (11, 12),
    (9, 13), (13, 14), (14, 15), (15, 16),
    (13, 17), (17, 18), (18, 19), (19, 20),
    (0, 17)
]


def distance(a, b):
    return np.linalg.norm(
        np.array([a.x, a.y]) -
        np.array([b.x, b.y])
    )


def classify_gesture(hand):
    # MediaPipe landmark indices:
    # 4 = thumb tip
    # 8 = index tip
    # 12 = middle tip
    # 16 = ring tip
    # 20 = pinky tip

    tips = [4, 8, 12, 16, 20]
    pips = [3, 6, 10, 14, 18]

    # Four fingers are considered extended when
    # their tips are above their PIP joints.
    extended = [
        hand[tips[i]].y < hand[pips[i]].y
        for i in range(1, 5)
    ]

    thumb_extended = (
            distance(hand[4], hand[5]) >
            distance(hand[3], hand[5]) * 1.15
    )

    index_up, middle_up, ring_up, pinky_up = extended

    # Count raised fingers.
    finger_count = sum(extended) + int(thumb_extended)

    thumb_index_distance = distance(hand[4], hand[8])

    # OK sign: thumb and index tips are close,
    # while the remaining fingers are extended.
    if (
            thumb_index_distance < 0.07
            and middle_up and ring_up and pinky_up
    ):
        return "OK SIGN", finger_count

    # Thumbs up/down: four fingers curled.
    if not any(extended) and thumb_extended:
        if hand[4].y < hand[3].y - 0.08:
            return "THUMBS UP", 1

        if hand[4].y > hand[3].y + 0.08:
            return "THUMBS DOWN", 1

    if finger_count == 0:
        return "FIST", 0

    if finger_count == 5:
        return "OPEN PALM", 5

    if (
            index_up and middle_up
            and not ring_up and not pinky_up
    ):
        return "PEACE SIGN", 2

    if finger_count == 3:
        return "THREE FINGERS", 3

    if finger_count == 4:
        return "FOUR FINGERS", 4

    if finger_count == 1:
        return "ONE FINGER", 1

    return "UNKNOWN", finger_count


def draw_hand(frame, landmarks):
    height, width, _ = frame.shape

    points = []

    for lm in landmarks:
        x = int(lm.x * width)
        y = int(lm.y * height)
        points.append((x, y))

    # Draw connections.
    for start, end in CONNECTIONS:
        cv2.line(
            frame,
            points[start],
            points[end],
            (0, 255, 0),
            2
        )

    # Draw landmarks.
    for point in points:
        cv2.circle(
            frame,
            point,
            5,
            (0, 0, 255),
            -1
        )


def send_landmarks_to_java(result):

    if not result.hand_landmarks:
        return

    # This first version records one hand at a time.
    landmarks = result.hand_landmarks[0]

    handedness = "Unknown"

    if result.handedness and result.handedness[0]:
        handedness = result.handedness[0][0].category_name

    payload = {
        "timestamp": int(time.time() * 1000),
        "handedness": handedness,
        "landmarks": [
            {
                "x": landmark.x,
                "y": landmark.y,
                "z": landmark.z
            }
            for landmark in landmarks
        ]
    }

    print(
        "LANDMARKS:" + json.dumps(payload, separators=(",", ":")),
        flush=True
    )



def main():
    if not os.path.exists(MODEL_PATH):
        print("ERROR: MediaPipe model not found", flush=True)
        return

    camera = cv2.VideoCapture(0)

    if not camera.isOpened():
        print("ERROR: Webcam unavailable", flush=True)
        return

    timestamp = 0
    start_time = time.monotonic()

    try:
        with HandLandmarker.create_from_options(options) as detector:

            print("READY", flush=True)

            while True:
                success, frame = camera.read()

                if not success:
                    break

                frame = cv2.flip(frame, 1)

                rgb = cv2.cvtColor(
                    frame,
                    cv2.COLOR_BGR2RGB
                )

                mp_image = mp.Image(
                    image_format=mp.ImageFormat.SRGB,
                    data=rgb
                )

                timestamp = max(
                    timestamp + 1,
                    int((time.monotonic() - start_time) * 1000)
                )

                result = detector.detect_for_video(mp_image, timestamp)
                send_landmarks_to_java(result)


                messages = []

                if result.hand_landmarks:

                    for index, hand in enumerate(
                            result.hand_landmarks
                    ):

                        draw_hand(frame, hand)

                        gesture, count = classify_gesture(hand)

                        handedness = "Hand"

                        if result.handedness:
                            handedness = (
                                result.handedness[index][0].category_name
                            )

                        messages.append(
                            f"{handedness}: {gesture} ({count})"
                        )

                        cv2.putText(
                            frame,
                            f"{handedness}: {gesture}",
                            (20, 40 + index * 40),
                            cv2.FONT_HERSHEY_SIMPLEX,
                            0.8,
                            (0, 255, 0),
                            2
                        )

                if not messages:
                    messages = ["NO HAND DETECTED"]

                # Send recognized gestures to Java.
                print(
                    "GESTURE:" + " | ".join(messages),
                    flush=True
                )

                cv2.imshow(
                    "MediaPipe Hand Recognition",
                    frame
                )

                if cv2.waitKey(1) & 0xFF == 27:
                    break



    except Exception as error:
        print("ERROR: " + str(error), flush=True)

    finally:
        camera.release()
        cv2.destroyAllWindows()


if __name__ == "__main__":
    main()
