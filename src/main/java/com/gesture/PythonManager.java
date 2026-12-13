
package com.gesture;

import java.io.*;
import java.nio.file.*;

public class PythonManager {

    private static final String PYTHON_DIR = "python";
    private static final String VENV_DIR = ".venv";

    private static String pythonExecutable() {

        boolean windows = System.getProperty("os.name")
                .toLowerCase().contains("win");

        return VENV_DIR + File.separator +
                (windows
                        ? "Scripts/python.exe"
                        : "bin/python");
    }

    public static void setup() throws Exception {

        boolean windows = System.getProperty("os.name")
                .toLowerCase().contains("win");

        Path venv = Paths.get(pythonExecutable());

        if (!Files.exists(venv)) {

            ProcessBuilder createVenv = new ProcessBuilder(
                    "python",
                    "-m",
                    "venv",
                    VENV_DIR
            );

            createVenv.inheritIO();

            int result = createVenv.start().waitFor();

            if (result != 0) {
                throw new RuntimeException(
                        "Could not create Python environment."
                );
            }
        }

        ProcessBuilder install = new ProcessBuilder(
                pythonExecutable(),
                "-m",
                "pip",
                "install",
                "-r",
                PYTHON_DIR + File.separator + "requirements.txt"
        );

        install.inheritIO();

        int result = install.start().waitFor();

        if (result != 0) {
            throw new RuntimeException(
                    "Could not install MediaPipe dependencies."
            );
        }
    }

    public static Process startDetector() throws Exception {

        return new ProcessBuilder(
                pythonExecutable(),
                PYTHON_DIR + File.separator + "hand_detector.py"
        )
                .redirectErrorStream(true)
                .start();
    }
}
