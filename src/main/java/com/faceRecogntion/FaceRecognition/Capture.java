package com.faceRecogntion.FaceRecognition;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import javax.swing.JOptionPane;

import org.bytedeco.javacpp.opencv_core.Mat;
import org.bytedeco.javacpp.opencv_core.Rect;
import org.bytedeco.javacpp.opencv_core.RectVector;
import org.bytedeco.javacpp.opencv_core.Size;
import org.bytedeco.javacpp.opencv_imgcodecs;
import org.bytedeco.javacpp.opencv_imgproc;
import org.bytedeco.javacpp.opencv_objdetect.CascadeClassifier;
import org.bytedeco.javacv.CanvasFrame;
import org.bytedeco.javacv.Frame;
import org.bytedeco.javacv.FrameGrabber.Exception;
import org.bytedeco.javacv.OpenCVFrameConverter;
import org.bytedeco.javacv.OpenCVFrameGrabber;

public class Capture {

    public void capture() throws Exception, InterruptedException {
        PathConfig.ensureDirs();

        String cascadePath = PathConfig.cascadePathFromResources();
        if (cascadePath == null) {
            throw new RuntimeException("Cannot load haarcascade_frontalface_alt.xml from resources.");
        }

        OpenCVFrameConverter.ToMat convertMat = new OpenCVFrameConverter.ToMat();
        OpenCVFrameGrabber camera = new OpenCVFrameGrabber(0);
        camera.start();

        CascadeClassifier faceDetector = new CascadeClassifier(cascadePath);

        CanvasFrame window = new CanvasFrame("Capture", CanvasFrame.getDefaultGamma() / camera.getGamma());
        Frame frame;
        int sampleTarget = 30;
        int sample = 0;

        String name = JOptionPane.showInputDialog("Enter Face Name");
        String personId = JOptionPane.showInputDialog("Enter Face ID (integer)");

        if (name == null || name.isBlank() || personId == null || personId.isBlank()) {
            window.dispose();
            camera.stop(); camera.close();
            throw new IllegalArgumentException("Name/ID is required.");
        }

        // Append to CSV (ID,Name)
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(PathConfig.CSV_PATH.toFile(), true))) {
            if (!Files.exists(PathConfig.CSV_PATH)) {
                try {
					Files.createFile(PathConfig.CSV_PATH);
				} catch (IOException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
            }
            bw.append(personId.trim()).append(",").append(name.trim());
            bw.newLine();
        } catch (IOException e) {
            e.printStackTrace();
        }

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

            if (faces.size() > 0) {
                // Take the first face
                Rect face = faces.get(0);
                Mat faceMat = new Mat(gray, face);
                opencv_imgproc.resize(faceMat, faceMat, new Size(160, 160));

                String fileName = name.trim() + "." + personId.trim() + "." + (sample + 1) + ".jpg";
                opencv_imgcodecs.imwrite(PathConfig.PHOTOS_DIR.resolve(fileName).toString(), faceMat);
                sample++;
                System.out.println("Saved: " + fileName + " (" + sample + "/" + sampleTarget + ")");
            }

            window.showImage(convertMat.convert(color));

            if (sample >= sampleTarget) {
                break;
            }
        }

        window.dispose();
        camera.stop(); camera.close();
        faceDetector.close();
    }
}
