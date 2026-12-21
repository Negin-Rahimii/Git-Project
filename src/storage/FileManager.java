package storage;

import datastructures.*;
import exceptions.StorageException;
import java.io.*;
import java.nio.charset.*;
import java.nio.file.*;

public class FileManager {
    private static final String REPO_DIR_NAME = ".mygit";
    private final Path root;
    public FileManager(String rootPath) {
        this.root = Paths.get(rootPath).toAbsolutePath().normalize();
    }

    public Path getRoot() {
        return root;
    }

    public boolean exists(String relativePath) {
        return Files.exists(resolve(relativePath));
    }

    public boolean isDirectory(String relativePath) {
        return Files.isDirectory(resolve(relativePath));
    }

    public boolean isEmptyOrMissing(String relativePath) {
        Path path = resolve(relativePath);
        if (!Files.exists(path)) {
            return true;
        }
        if (!Files.isDirectory(path)) {
            return false;
        }
        File[] children = path.toFile().listFiles();
        return children == null || children.length == 0;
    }

    public byte[] readBytes(String relativePath) {
        try {
            return Files.readAllBytes(resolve(relativePath));
        } catch (IOException e) {
            throw new StorageException("Cannot read file: " + relativePath);
        }
    }

    public String readText(String relativePath) {
        return new String(readBytes(relativePath), StandardCharsets.UTF_8);
    }

    public void writeBytes(String relativePath, byte[] content) {
        Path target = resolve(relativePath);
        try {
            Path parent = target.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.write(target, content);
        } catch (IOException e) {
            throw new StorageException("Cannot write file: " + relativePath);
        }
    }

    public void writeText(String relativePath, String text) {
        writeBytes(relativePath, text.getBytes(StandardCharsets.UTF_8));
    }

    public void createDirectories(String relativePath) {
        try {
            Files.createDirectories(resolve(relativePath));
        } catch (IOException e) {
            throw new StorageException("Cannot create directory: " + relativePath);
        }
    }

    public void copy(String sourceRelative, String targetRelative) {
        Path source = resolve(sourceRelative);
        Path target = resolve(targetRelative);
        try {
            Path parent = target.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new StorageException("Cannot copy file: " + sourceRelative);
        }
    }

    public void delete(String relativePath) {
        try {
            Files.deleteIfExists(resolve(relativePath));
        } catch (IOException e) {
            throw new StorageException("Cannot delete: " + relativePath);
        }
    }

    public void deleteRecursively(String relativePath) {
        File target = resolve(relativePath).toFile();
        if (target.exists()) {
            deleteTree(target);
        }
    }

    public void deleteEmptyParents(String relativePath) {
        Path dir = resolve(relativePath).getParent();
        while (dir != null && !dir.equals(root) && dir.startsWith(root)) {
            File[] children = dir.toFile().listFiles();
            if (children == null || children.length > 0) {
                return;
            }
            try {
                Files.delete(dir);
            } catch (IOException e) {
                throw new StorageException("Cannot delete directory: " + dir);
            }
            dir = dir.getParent();
        }
    }

    public MyArrayList<String> listFiles(String relativePath) {
        AVLTree<String, String> sorted = new AVLTree<>();
        collectFiles(resolve(relativePath).toFile(), sorted);
        return sorted.keys();
    }

    public MyArrayList<String> listDirectory(String relativePath) {
        AVLTree<String, String> sorted = new AVLTree<>();
        File[] children = resolve(relativePath).toFile().listFiles();
        if (children != null) {
            for (File child : children) {
                sorted.put(child.getName(), child.getName());
            }
        }
        return sorted.keys();
    }

    private void collectFiles(File current, AVLTree<String, String> result) {
        if (current.isFile()) {
            String relative = relativeOf(current.toPath());
            result.put(relative, relative);
            return;
        }
        File[] children = current.listFiles();
        if (children == null) {
            return;
        }
        for (File child : children) {
            if (child.getName().equals(REPO_DIR_NAME)) {
                continue;
            }
            collectFiles(child, result);
        }
    }

    private void deleteTree(File target) {
        File[] children = target.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteTree(child);
            }
        }
        if (!target.delete()) {
            throw new StorageException("Cannot delete: " + target.getName());
        }
    }

    private String relativeOf(Path path) {
        Path normalized = path.toAbsolutePath().normalize();
        return root.relativize(normalized).toString().replace('\\', '/');
    }

    private Path resolve(String relativePath) {
        Path resolved = root.resolve(relativePath).normalize();
        if (!resolved.startsWith(root)) {
            throw new StorageException("Path is outside of the allowed root: " + relativePath);
        }
        return resolved;
    }
}