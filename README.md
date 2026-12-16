This project uses java for most of its code relating to logic and UI (Swing and awt), and uses Python for hand gesture recognition (mediapipe). 
The Python mediapipe implementation uses 21 landmarks in order to recognize the shape of a recorded hand and the gesture it is currently making.
A user would perform a certain set of hand gestures and the program recognizes that in order and matches it with its own hand gesture set.
A user then should be able to record and compare the hand landmark data to find similarities. 
Lastly, the user is able to make a “handshake lock” which is a sequence of recorded hand landmark data JSONs;
which then can be unlocked by a chosen sequence of recorded and landmark data JSONs.
