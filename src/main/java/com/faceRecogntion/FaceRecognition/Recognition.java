package com.faceRecogntion.FaceRecognition;

import static org.bytedeco.javacpp.opencv_face.createLBPHFaceRecognizer;

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;

import org.bytedeco.javacpp.DoublePointer;
import org.bytedeco.javacpp.IntPointer;
import org.bytedeco.javacpp.opencv_core;
import org.bytedeco.javacpp.opencv_core.Mat;
import org.bytedeco.javacpp.opencv_core.Point;
import org.bytedeco.javacpp.opencv_core.Rect;
import org.bytedeco.javacpp.opencv_core.RectVector;
import org.bytedeco.javacpp.opencv_core.Scalar;
import org.bytedeco.javacpp.opencv_core.Size;
import org.bytedeco.javacpp.opencv_face.FaceRecognizer;
import org.bytedeco.javacpp.opencv_imgproc;
import org.bytedeco.javacpp.opencv_objdetect.CascadeClassifier;
import org.bytedeco.javacv.CanvasFrame;
import org.bytedeco.javacv.Frame;
import org.bytedeco.javacv.FrameGrabber.Exception;
import org.bytedeco.javacv.OpenCVFrameConverter;
import org.bytedeco.javacv.OpenCVFrameGrabber;

class EscapeKey extends KeyAdapter {
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_ESCAPE) System.exit(0);
    }
}

public class Recognition {

    // Lower is stricter; tune if you get false positives/negatives
    private static final double MATCH_THRESHOLD = 150.0;

    public void recog() throws InterruptedException, IOException {
        PathConfig.ensureDirs();

        String cascadePath = PathConfig.cascadePathFromResources();
        if (cascadePath == null) {
            throw new RuntimeException("Cannot load haarcascade_frontalface_alt.xml from resources.");
        }

        // Load ID->Name map
        HashMap<String, String> idToName = new HashMap<>();
        if (Files.exists(PathConfig.CSV_PATH)) {
            try {
                List<String> lines = Files.readAllLines(PathConfig.CSV_PATH);
                for (String line : lines) {
                    String[] parts = line.split(",");
                    if (parts.length >= 2) idToName.put(parts[0].trim(), parts[1].trim());
                }
            } catch (Exception e) {
                System.err.println("Error reading CSV: " + e.getMessage());
            }
        } else {
            System.err.println("namedata.csv not found at: " + PathConfig.CSV_PATH.toAbsolutePath());
        }

        OpenCVFrameConverter.ToMat convertMat = new OpenCVFrameConverter.ToMat();
        OpenCVFrameGrabber camera = new OpenCVFrameGrabber(0);
        camera.start();

        CascadeClassifier faceDetector = new CascadeClassifier(cascadePath);

        FaceRecognizer recognizer = createLBPHFaceRecognizer(); // or LBPHFaceRecognizer.create()
        boolean recognitionEnabled = false;
        if (Files.exists(PathConfig.MODEL_PATH)) {
            recognizer.load(PathConfig.MODEL_PATH.toString());
            recognizer.setThreshold(MATCH_THRESHOLD);
            recognitionEnabled = true;
        } else {
            System.out.println("Model not found. Detection-only mode.");
        }

        CanvasFrame window = new CanvasFrame("Face Recognition", CanvasFrame.getDefaultGamma() / camera.getGamma());
        window.addKeyListener(new EscapeKey());
        window.addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowClosing(java.awt.event.WindowEvent e) { System.exit(0); }
        });

        Frame frame;
        while ((frame = camera.grab()) != null && window.isVisible()) {
            Mat color = convertMat.convert(frame);
            if (color == null || color.empty()) {
                window.showImage(frame);
                continue;
            }

            Mat gray = new Mat();
            opencv_imgproc.cvtColor(color, gray, opencv_imgproc.COLOR_BGR2GRAY);

            RectVector faces = new RectVector();
            faceDetector.detectMultiScale(gray, faces, 1.1, 2, 0, new Size(150, 150), new Size(500, 500));

            for (int i = 0; i < faces.size(); i++) {
                Rect face = faces.get(i);
                org.bytedeco.javacpp.opencv_imgproc.rectangle(color, face, new Scalar(0, 0, 255, 0), 2, 8, 0);

                String labelText = "Unknown";
                if (recognitionEnabled) {
                    Mat faceMat = new Mat(gray, face);
                    opencv_imgproc.resize(faceMat, faceMat, new Size(160, 160));

                    IntPointer label = new IntPointer(1);
                    DoublePointer confidence = new DoublePointer(1);
                    recognizer.predict(faceMat, label, confidence);

                    int predictedLabel = label.get(0);
                    double conf = confidence.get(0);

                    if (predictedLabel != -1 && conf < MATCH_THRESHOLD) {
                        String name = idToName.getOrDefault(String.valueOf(predictedLabel), "ID " + predictedLabel);
                        labelText = name + " - " + String.format("%.2f", conf);
                    }
                }

                int x = Math.max(face.tl().x() - 10, 0);
                int y = Math.max(face.tl().y() - 10, 0);
                opencv_imgproc.putText(color, labelText, new Point(x, y),
                        opencv_core.FONT_HERSHEY_PLAIN, 1.4, new Scalar(0, 255, 0, 0), 2, 0, false);
            }

            window.showImage(convertMat.convert(color));
        }

        camera.stop(); camera.close();
        window.dispose();
    }
}
