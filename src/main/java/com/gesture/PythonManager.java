
package com.gesture;

import java.io.*;
import java.nio.file.*;

public class PythonManager {

    private static final String VENV_DIR = ".venv";
    private static final String REQUIREMENTS =
            "python/requirements.txt";

    private static String getPythonExecutable() {

        boolean windows = System.getProperty("os.name")
                .toLowerCase().contains("win");

        return VENV_DIR + File.separator +
                (windows
                        ? "Scripts/python.exe"
                        : "bin/python");
    }

    private static String findSystemPython() {

        String[] candidates = {
                "python",
                "python3",
                "py"
        };

        for (String candidate : candidates) {

            try {

                Process process = new ProcessBuilder(
                        candidate,
                        "--version"
                )
                        .redirectErrorStream(true)
                        .start();

                if (process.waitFor() == 0) {
                    return candidate;
                }

            } catch (Exception ignored) {
                // Try the next candidate.
            }
        }

        throw new RuntimeException(
                "Python 3 was not found. Please install Python."
        );
    }

    public static void setup() throws Exception {

        Path venv = Paths.get(getPythonExecutable());

        if (!Files.exists(venv)) {

            String systemPython = findSystemPython();

            Process createVenv = new ProcessBuilder(
                    systemPython,
                    "-m",
                    "venv",
                    VENV_DIR
            )
                    .inheritIO()
                    .start();

            if (createVenv.waitFor() != 0) {
                throw new RuntimeException(
                        "Failed to create Python environment."
                );
            }
        }

        Process install = new ProcessBuilder(
                getPythonExecutable(),
                "-m",
                "pip",
                "install",
                "-r",
                REQUIREMENTS
        )
                .inheritIO()
                .start();

        if (install.waitFor() != 0) {
            throw new RuntimeException(
                    "Failed to install Python dependencies."
            );
        }
    }

    public static Process startDetector() throws IOException {

        return new ProcessBuilder(
                getPythonExecutable(),
                "python/hand_detector.py"
        )
                .redirectErrorStream(true)
                .start();
    }
}
