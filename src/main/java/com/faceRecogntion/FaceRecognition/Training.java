package com.faceRecogntion.FaceRecognition;

import static org.bytedeco.javacpp.opencv_face.createLBPHFaceRecognizer;

import java.io.File;
import java.io.FilenameFilter;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;

import org.bytedeco.javacpp.opencv_core;
import org.bytedeco.javacpp.opencv_core.Mat;
import org.bytedeco.javacpp.opencv_core.MatVector;
import org.bytedeco.javacpp.opencv_core.Size;
import org.bytedeco.javacpp.opencv_face.FaceRecognizer;
import org.bytedeco.javacpp.opencv_imgcodecs;
import org.bytedeco.javacpp.opencv_imgproc;

public class Training {

    public void training() {
        PathConfig.ensureDirs();
        File directory = PathConfig.PHOTOS_DIR.toFile();

        if (!directory.exists() || !directory.isDirectory()) {
            JOptionPane.showMessageDialog(null, "Dataset folder invalid:\n" + directory.getAbsolutePath());
            return;
        }

        FilenameFilter imageFilter = (dir, name) ->
            name.toLowerCase().endsWith(".jpg") ||
            name.toLowerCase().endsWith(".jpeg") ||
            name.toLowerCase().endsWith(".png");

        File[] files = directory.listFiles(imageFilter);
        if (files == null || files.length == 0) {
            JOptionPane.showMessageDialog(null, "No images found in:\n" + directory.getAbsolutePath());
            return;
        }

        List<Mat> photosList = new ArrayList<>();
        List<Integer> labelsList = new ArrayList<>();

        for (File image : files) {
            Mat photo = opencv_imgcodecs.imread(image.getAbsolutePath(), opencv_imgcodecs.IMREAD_GRAYSCALE);
            if (photo == null || photo.empty()) {
                System.err.println("Could not read: " + image.getName());
                continue;
            }

            // Expected filename: name.ID.sample.jpg
            String[] parts = image.getName().split("\\.");
            if (parts.length < 3) {
                System.err.println("Invalid filename (skipping): " + image.getName());
                continue;
            }

            int personId;
            try {
                personId = Integer.parseInt(parts[1]);
            } catch (NumberFormatException nfe) {
                System.err.println("Invalid ID (skipping): " + image.getName());
                continue;
            }

            opencv_imgproc.resize(photo, photo, new Size(160, 160));
            photosList.add(photo);
            labelsList.add(personId);
        }

        if (photosList.isEmpty()) {
            JOptionPane.showMessageDialog(null, "No valid images to train.");
            return;
        }

        MatVector photos = new MatVector(photosList.size());
        Mat labels = new Mat(photosList.size(), 1, opencv_core.CV_32SC1);
        IntBuffer labelsBuf = labels.createBuffer();

        for (int i = 0; i < photosList.size(); i++) {
            photos.put(i, photosList.get(i));
            labelsBuf.put(i, labelsList.get(i));
        }

        FaceRecognizer lbph = createLBPHFaceRecognizer(); // if on newer JavaCV: LBPHFaceRecognizer.create()
        lbph.train(photos, labels);
        lbph.save(PathConfig.MODEL_PATH.toString());

        JOptionPane.showMessageDialog(
            null,
            "Training complete.\nModel: " + PathConfig.MODEL_PATH.toAbsolutePath(),
            "FACE RECOGNITION",
            JOptionPane.INFORMATION_MESSAGE
        );
    }
}
