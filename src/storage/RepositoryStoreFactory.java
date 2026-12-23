package storage;

public interface RepositoryStoreFactory {
    RepositoryStore create(String rootPath);
    String absolutePath(String path);
}