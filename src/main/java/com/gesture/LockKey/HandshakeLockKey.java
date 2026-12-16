package com.gesture.LockKey;

import com.gesture.GestureComparator;
import com.gesture.GestureData;

import javax.swing.*;
import java.awt.*;
import java.io.File;

public class HandshakeLockKey extends Component {
    final private double MINIMUM_SIMILARITY = 75.0;

    /***
     * A Handshake Lock that is "locked" with three recordings
     *
     */


    public HandshakeData createHandshakeLock(){
        HandshakeData lockData = new HandshakeData();

        JFileChooser chooser = new JFileChooser(
                new File("data/recordings")
        );
        for (int i = 0; i < 3; i++) {
            chooser.setDialogTitle("Select a Gesture Recording that will act as a 'lock'.");
            int result = chooser.showOpenDialog(this);

            if (result != JFileChooser.APPROVE_OPTION) {
                return lockData;
            }
            File file = chooser.getSelectedFile();

            System.out.println(file.getName());
            lockData.addData(file);
        }
        return lockData;
    }

    /***
     * Unlocks a given HandshakeLock by providing three prompts to compare it with.
     */
    public boolean unlockHandshakeLock(HandshakeData lockData) {
        //create a gesture comparator
        final GestureComparator gestureComparator = new GestureComparator();
        //create a file chooser to decide which recordings will act as keys
        JFileChooser chooser = new JFileChooser(new File("data/recordings"));


        //key data holds the data that will becompared with lock.
        HandshakeData keyData = new HandshakeData();
        for (int i = 0; i < 3; i++) {
            chooser.setDialogTitle("Select a Gesture Recording that will act as a 'key' (" + i + ")." );
            int result = chooser.showOpenDialog(this);

            if (result != JFileChooser.APPROVE_OPTION) {
                break;
            }
            File file = chooser.getSelectedFile();
            System.out.println(file.getName());

            keyData.addData(file);
        }


        //now compare and see if lock and key data are above a certain threshold
        try {
            for (int i = 0; i < 3; i++) {
                GestureData lockCompare =
                        gestureComparator.loadRecording(
                                lockData.removeData().toPath()
                        );
                GestureData keyCompare =
                        gestureComparator.loadRecording(
                                keyData.removeData().toPath()
                        );

                GestureComparator.Comparison comparison =
                        gestureComparator.compare(lockCompare, keyCompare);


                double similarity = comparison.getSimilarityPercent();
                System.out.println(similarity);
                //similarity is below threshold; so it fails
                if (similarity < MINIMUM_SIMILARITY) {
                    JOptionPane.showMessageDialog(
                            this,
                            "The provided keys were not similar enough to the lock",
                            "Access Denied",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                    return false;

                }

            }

            //all provided similarity tests are above or equal to min; so it suceeds
            JOptionPane.showMessageDialog(
                    this,
                    "The provided keys are sufficient.",
                    "Access Granted",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return true;

        } catch (Exception e) {
            //error results in fail
            JOptionPane.showMessageDialog(
                    this,
                    "Unlocking ran into an error: " + e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
            return false;
        }
    }
}
