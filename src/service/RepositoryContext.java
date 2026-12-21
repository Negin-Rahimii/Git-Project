package service;

import core.Repository;
import exceptions.RepositoryNotInitializedException;
import storage.RepositoryStore;

public class RepositoryContext {
    private final RepositoryStore store;
    private final String rootPath;
    private Repository repository;
    public RepositoryContext(RepositoryStore store, String rootPath) {
        this.store = store;
        this.rootPath = rootPath;
        this.repository = null;
    }

    public RepositoryStore getStore() {
        return store;
    }

    public String getRootPath() {
        return rootPath;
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

    public void setRepository(Repository repository) {
        this.repository = repository;
    }

    public void save() {
        if (repository != null) {
            store.saveState(repository);
        }
    }
}