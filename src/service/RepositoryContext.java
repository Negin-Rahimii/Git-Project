package service;

import core.Repository;
import exceptions.*;
import storage.*;

public class RepositoryContext {
    private final RepositoryStoreFactory factory;
    private RepositoryStore store;
    private String rootPath;
    private Repository repository;
    public RepositoryContext(RepositoryStoreFactory factory, String rootPath) {
        this.factory = factory;
        this.rootPath = rootPath;
        this.store = factory.create(rootPath);
        this.repository = null;
    }

    public RepositoryStore getStore() {
        return store;
    }

    public String getRootPath() {
        return rootPath;
    }

    public RepositoryStore openStore(String path) {
        return factory.create(path);
    }

    public String absolutePath(String path) {
        return factory.absolutePath(path);
    }

    public boolean isInitialized() {
        return store.isInitialized();
    }

    public Repository requireRepository() {
        if (!store.isInitialized()) {
            throw new RepositoryNotInitializedException();
        }
        if (repository == null) {
            repository = store.load();
        }
        return repository;
    }

    public String requireRemotePath() {
        Repository repo = requireRepository();
        if (!repo.getConfig().hasRemote()) {
            throw new RemoteException("No remote is set. Run 'git remote <path>' first");
        }
        return repo.getConfig().getRemotePath();
    }

    public void setRepository(Repository repository) {
        this.repository = repository;
    }

    public void reload() {
        this.repository = store.load();
    }

    public void switchTo(String newRootPath) {
        this.rootPath = newRootPath;
        this.store = factory.create(newRootPath);
        this.repository = null;
    }

    public void save() {
        if (repository != null) {
            store.saveState(repository);
        }
    }
}