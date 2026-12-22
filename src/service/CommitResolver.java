package service;

import core.*;
import datastructures.MyArrayList;
import exceptions.*;

public class CommitResolver {
    private static final int MIN_PREFIX_LENGTH = 4;
    public Commit resolve(Repository repo, String id) {
        Commit exact = repo.findCommit(id);
        if (exact != null) {
            return exact;
        }
        if (id.length() >= MIN_PREFIX_LENGTH) {
            MyArrayList<String> keys = repo.getCommits().keys();
            Commit found = null;
            for (int i = 0; i < keys.size(); i++) {
                if (keys.get(i).startsWith(id)) {
                    if (found != null) {
                        throw new InvalidInputException("Ambiguous commit id: " + id);
                    }
                    found = repo.findCommit(keys.get(i));
                }
            }
            if (found != null) {
                return found;
            }
        }
        throw new CommitNotFoundException(id);
    }
}