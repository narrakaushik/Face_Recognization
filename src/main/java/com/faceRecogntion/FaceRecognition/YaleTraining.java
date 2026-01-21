package com.faceRecogntion.FaceRecognition;

import java.io.File;
import java.io.FilenameFilter;
import java.nio.IntBuffer;
import javax.swing.JOptionPane;

import org.bytedeco.javacpp.opencv_core;
import org.bytedeco.javacpp.opencv_core.Mat;
import org.bytedeco.javacpp.opencv_core.MatVector;
import org.bytedeco.javacpp.opencv_core.Size;
import org.bytedeco.javacpp.opencv_face.FaceRecognizer;
import org.bytedeco.javacpp.opencv_imgcodecs;
import org.bytedeco.javacpp.opencv_imgproc;

import static org.bytedeco.javacpp.opencv_face.createLBPHFaceRecognizer;

public class YaleTraining {

    public static void main(String[] args) {
        new YaleTraining().yaleTraining();
    }

    public void yaleTraining() {
        // Path to training images
        String trainingPath = "C:\\Users\\INDIA\\Desktop\\trainingImages";

        File directory = new File(trainingPath);

        // Check if directory exists
        if (!directory.exists() || !directory.isDirectory()) {
            JOptionPane.showMessageDialog(null, "Training directory not found: " + trainingPath,
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Filter only images
        FilenameFilter imageFilter = new FilenameFilter() {
            public boolean accept(File dir, String name) {
                String lower = name.toLowerCase();
                return lower.endsWith(".jpg") || lower.endsWith(".jpeg") ||
                       lower.endsWith(".gif") || lower.endsWith(".png");
            }
        };

        File[] files = directory.listFiles(imageFilter);

        // Handle null or empty file list
        if (files == null || files.length == 0) {
            JOptionPane.showMessageDialog(null, "No training images found in: " + trainingPath,
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        MatVector photos = new MatVector(files.length);
        Mat labels = new Mat(files.length, 1, opencv_core.CV_32SC1);
        IntBuffer bufferLabels = labels.createBuffer();

        int counter = 0;

        for (File image : files) {
            // Read as grayscale
            Mat photo = opencv_imgcodecs.imread(image.getAbsolutePath(),
                    opencv_imgcodecs.IMREAD_GRAYSCALE);

            if (photo.empty()) {
                System.out.println("Skipping invalid image: " + image.getName());
                continue;
            }

            // Extract label from filename (change substring logic as per your naming convention)
            int personId;
            try {
                personId = Integer.parseInt(image.getName().replaceAll("\\D+", ""));
            } catch (NumberFormatException e) {
                System.out.println("Skipping file (invalid ID in name): " + image.getName());
                continue;
            }

            // Resize image to standard size
            opencv_imgproc.resize(photo, photo, new Size(160, 160));

            photos.put(counter, photo);
            bufferLabels.put(counter, personId);
            counter++;
        }

        // Train with LBPH
        FaceRecognizer lbph = createLBPHFaceRecognizer(12, 10, 15, 15, 0);
        lbph.train(photos, labels);

        // Save the trained model to a file
        String modelPath = trainingPath + "\\classifierLBPHYale.yml";
        File modelFile = new File(modelPath);

        // Ensure directory exists
        if (!modelFile.getParentFile().exists()) {
            modelFile.getParentFile().mkdirs();
        }

        lbph.save(modelPath);

        JOptionPane.showMessageDialog(null,
                "Training Complete!\nSaved to: " + modelPath,
                "FACE RECOGNITION",
                JOptionPane.INFORMATION_MESSAGE);
    }
}
