package com.faceRecogntion.FaceRecognition;


import java.io.File;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class PathConfig {
    private PathConfig() {}

    // All artifacts go here: <projectDir>/data
    public static final Path BASE_DIR = Paths.get(System.getProperty("user.dir"), "data");
    public static final Path PHOTOS_DIR = BASE_DIR.resolve("photos");
    public static final Path CSV_PATH   = BASE_DIR.resolve("namedata.csv");
    public static final Path MODEL_PATH = BASE_DIR.resolve("classifierLBPH.yml");

    // Put haarcascade_frontalface_alt.xml in src/main/resources/
    public static String cascadePathFromResources() {
        try {
            URL url = PathConfig.class.getResource("/haarcascade_frontalface_alt.xml");
            if (url == null) return null;
            // Some OpenCV loaders need a real file path, so copy to data on first run
            Path target = BASE_DIR.resolve("haarcascade_frontalface_alt.xml");
            if (!Files.exists(target)) {
                Files.createDirectories(BASE_DIR);
                Files.copy(url.openStream(), target);
            }
            return target.toAbsolutePath().toString();
        } catch (Exception e) {
            return null;
        }
    }

    public static void ensureDirs() {
        try {
            Files.createDirectories(PHOTOS_DIR);
            Files.createDirectories(BASE_DIR);
        } catch (Exception ignored) {}
    }
}
