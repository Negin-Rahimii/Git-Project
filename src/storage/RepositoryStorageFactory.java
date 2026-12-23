package storage;

import exceptions.StorageException;
import java.nio.file.InvalidPathException;
import java.nio.file.Paths;

public class RepositoryStorageFactory implements RepositoryStoreFactory {

    @Override
    public RepositoryStore create(String rootPath) {
        return new RepositoryStorage(rootPath);
    }

    @Override
    public String absolutePath(String path) {
        try {
            return Paths.get(path).toAbsolutePath().normalize().toString();
        } catch (InvalidPathException e) {
            throw new StorageException("Invalid path: " + path);
        }
    }
}