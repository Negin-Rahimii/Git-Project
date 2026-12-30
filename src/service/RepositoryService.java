package service;

import core.Repository;
import exceptions.*;
import java.io.File;

public class RepositoryService {
    private final RepositoryContext context;
    public RepositoryService(RepositoryContext context) {
        this.context = context;
    }

    public String init() {
        if (context.isInitialized()) {
            throw new RepositoryAlreadyExistsException();
        }
        context.getStore().initialize();
        context.setRepository(context.getStore().load());
        return "Initialized empty repository in " + context.getRootPath() + File.separator + ".mygit";    }

    public String register(String name, String email) {
        if (name == null || name.trim().isEmpty()) {
            throw new InvalidInputException("Name must not be empty");
        }
        if (email == null || !email.contains("@")) {
            throw new InvalidInputException("Email must contain @");
        }
        Repository repo = context.requireRepository();
        repo.getConfig().setUser(name, email);
        context.save();
        return "Author set to " + repo.getConfig().authorString();
    }
}