package storage;

import core.*;
import core.PullRequest;
import datastructures.MyArrayList;

public interface RepositoryStore {

    boolean isInitialized();

    void initialize();

    Repository load();

    void saveState(Repository repository);

    void saveCommit(Commit commit);

    byte[] readCommitFile(Commit commit, String path);

    void writeCommitFile(String commitId, String path, byte[] content);

    byte[] readStagingFile(String path);

    void writeStagingFile(String path, byte[] content);

    void deleteStagingFile(String path);

    void clearStagingFiles();

    boolean workspaceFileExists(String path);

    byte[] readWorkspaceFile(String path);

    void writeWorkspaceFile(String path, byte[] content);

    void deleteWorkspaceFile(String path);

    MyArrayList<String> listWorkspaceFiles();

    boolean isRootEmptyOrMissing();

    void savePullRequest(PullRequest request);

    MyArrayList<PullRequest> loadPullRequests();
}