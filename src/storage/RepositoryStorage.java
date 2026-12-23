package storage;

import core.*;
import core.PullRequest;
import core.PullRequestStatus;
import datastructures.*;
import exceptions.StorageException;

public class RepositoryStorage implements RepositoryStore {
    private static final String REPO = ".mygit";
    private static final String HEAD_FILE = REPO + "/HEAD";
    private static final String CONFIG_FILE = REPO + "/config";
    private static final String MERGE_FILE = REPO + "/MERGE_STATE";
    private static final String COMMITS_DIR = REPO + "/commits";
    private static final String HEADS_DIR = REPO + "/refs/heads";
    private static final String STAGING_DIR = REPO + "/staging";
    private static final String STAGING_INDEX = STAGING_DIR + "/INDEX";
    private static final String STAGING_FILES = STAGING_DIR + "/files";
    private static final String PR_DIR = REPO + "/pull-requests";
    private static final String REF_PREFIX = "ref: ";
    private final FileManager files;
    public RepositoryStorage(String rootPath) {
        this.files = new FileManager(rootPath);
    }

    @Override
    public boolean isInitialized() {
        return files.exists(HEAD_FILE);
    }

    @Override
    public void initialize() {
        files.createDirectories(COMMITS_DIR);
        files.createDirectories(HEADS_DIR);
        files.createDirectories(STAGING_DIR);
        files.writeText(HEAD_FILE, REF_PREFIX + Repository.DEFAULT_BRANCH);
        files.writeText(CONFIG_FILE, "name=\nemail=\nremote=\n");
        files.writeText(HEADS_DIR + "/" + Repository.DEFAULT_BRANCH, "commit=\nparent=\nfork=\n");
        files.writeText(STAGING_INDEX, "");
    }

    @Override
    public Repository load() {
        if (!isInitialized()) {
            throw new StorageException("Repository is not initialized");
        }
        Repository repo = new Repository();
        loadConfig(repo);
        loadCommits(repo);
        loadBranches(repo);
        rebuildBranchLists(repo);
        loadHead(repo);
        loadStaging(repo);
        loadMergeState(repo);
        return repo;
    }

    @Override
    public void saveState(Repository repo) {
        String head = repo.isDetached() ? repo.getHeadValue() : REF_PREFIX + repo.getHeadValue();
        files.writeText(HEAD_FILE, head);
        saveConfig(repo);
        saveBranches(repo);
        saveStaging(repo);
        saveMergeState(repo);
    }

    @Override
    public void saveCommit(Commit commit) {
        String base = COMMITS_DIR + "/" + commit.getHash();
        StringBuilder meta = new StringBuilder();
        meta.append("parent=").append(nullToEmpty(commit.getParentHash())).append('\n');
        meta.append("author=").append(commit.getAuthor()).append('\n');
        meta.append("timestamp=").append(commit.getTimestamp()).append('\n');
        meta.append("message=").append(escape(commit.getMessage())).append('\n');
        files.writeText(base + "/meta", meta.toString());
        StringBuilder list = new StringBuilder();
        MyArrayList<TrackedFile> tracked = commit.getFiles().values();
        for (int i = 0; i < tracked.size(); i++) {
            TrackedFile file = tracked.get(i);
            if (file.isPointer()) {
                list.append("R\t").append(file.getHash()).append('\t').append(file.getSourceCommitId()).append('\t').append(file.getPath()).append('\n');
            } else {
                list.append("P\t").append(file.getHash()).append('\t').append(file.getPath()).append('\n');
            }
        }
        files.writeText(base + "/filelist", list.toString());
    }

    @Override
    public byte[] readCommitFile(Commit commit, String path) {
        TrackedFile file = commit.getFiles().get(path);
        if (file == null) {
            throw new StorageException("File is not in commit: " + path);
        }
        String physicalId = file.isPointer() ? file.getSourceCommitId() : commit.getHash();
        return files.readBytes(COMMITS_DIR + "/" + physicalId + "/files/" + path);
    }

    @Override
    public void writeCommitFile(String commitId, String path, byte[] content) {
        files.writeBytes(COMMITS_DIR + "/" + commitId + "/files/" + path, content);
    }

    @Override
    public byte[] readStagingFile(String path) {
        return files.readBytes(STAGING_FILES + "/" + path);
    }

    @Override
    public void writeStagingFile(String path, byte[] content) {
        files.writeBytes(STAGING_FILES + "/" + path, content);
    }

    @Override
    public void deleteStagingFile(String path) {
        files.delete(STAGING_FILES + "/" + path);
    }

    @Override
    public void clearStagingFiles() {
        files.deleteRecursively(STAGING_FILES);
    }

    @Override
    public boolean workspaceFileExists(String path) {
        checkWorkspacePath(path);
        return files.exists(path);
    }

    @Override
    public byte[] readWorkspaceFile(String path) {
        checkWorkspacePath(path);
        return files.readBytes(path);
    }

    @Override
    public void writeWorkspaceFile(String path, byte[] content) {
        checkWorkspacePath(path);
        files.writeBytes(path, content);
    }

    @Override
    public void deleteWorkspaceFile(String path) {
        checkWorkspacePath(path);
        files.delete(path);
        files.deleteEmptyParents(path);
    }

    @Override
    public MyArrayList<String> listWorkspaceFiles() {
        return files.listFiles("");
    }

    @Override
    public boolean isRootEmptyOrMissing() {
        return files.isEmptyOrMissing("");
    }

    @Override
    public void savePullRequest(PullRequest request) {
        String text = "id=" + request.getId() + "\n" + "title=" + escape(request.getTitle()) + "\n" + "source=" + request.getSourceBranch() + "\n" + "target=" + request.getTargetBranch() + "\n" + "status=" + request.getStatus().name() + "\n";
        files.writeText(PR_DIR + "/" + request.getId(), text);
    }

    @Override
    public MyArrayList<PullRequest> loadPullRequests() {
        if (!files.exists(PR_DIR)) {
            return new MyArrayList<>();
        }
        AVLTree<Integer, PullRequest> sorted = new AVLTree<>();
        MyArrayList<String> names = files.listDirectory(PR_DIR);
        for (int i = 0; i < names.size(); i++) {
            String[] lines = lines(files.readText(PR_DIR + "/" + names.get(i)));
            try {
                int id = Integer.parseInt(valueOf(lines, "id"));
                PullRequestStatus status = PullRequestStatus.valueOf(valueOf(lines, "status"));
                sorted.put(id, new PullRequest(id, unescape(valueOf(lines, "title")), valueOf(lines, "source"), valueOf(lines, "target"), status));
            } catch (IllegalArgumentException e) {
                throw corrupt("pull request " + names.get(i));
            }
        }
        return sorted.values();
    }

    private void loadConfig(Repository repo) {
        String[] lines = lines(files.readText(CONFIG_FILE));
        String name = valueOf(lines, "name");
        String email = valueOf(lines, "email");
        String remote = valueOf(lines, "remote");
        if (!name.isEmpty() && !email.isEmpty()) {
            repo.getConfig().setUser(name, email);
        }
        if (!remote.isEmpty()) {
            repo.getConfig().setRemotePath(remote);
        }
    }

    private void loadCommits(Repository repo) {
        MyArrayList<String> ids = files.listDirectory(COMMITS_DIR);
        for (int i = 0; i < ids.size(); i++) {
            repo.addCommit(loadCommit(ids.get(i)));
        }
    }

    private Commit loadCommit(String id) {
        String base = COMMITS_DIR + "/" + id;
        String[] meta = lines(files.readText(base + "/meta"));
        String parent = emptyToNull(valueOf(meta, "parent"));
        String author = valueOf(meta, "author");
        long timestamp = parseLong(valueOf(meta, "timestamp"));
        String message = unescape(valueOf(meta, "message"));
        AVLTree<String, TrackedFile> tree = new AVLTree<>();
        String[] list = lines(files.readText(base + "/filelist"));
        for (String line : list) {
            if (line.isEmpty()) {
                continue;
            }
            String[] parts = line.split("\t", -1);
            if (parts[0].equals("P") && parts.length >= 3) {
                tree.put(parts[2], TrackedFile.physical(parts[2], parts[1]));
            } else if (parts[0].equals("R") && parts.length >= 4) {
                tree.put(parts[3], TrackedFile.pointer(parts[3], parts[1], parts[2]));
            } else {
                throw corrupt("file list of commit " + id);
            }
        }
        return new Commit(id, parent, author, timestamp, message, tree);
    }

    private void loadBranches(Repository repo) {
        MyArrayList<String> names = files.listDirectory(HEADS_DIR);
        MyArrayList<String> pending = new MyArrayList<>();
        for (int k = 0; k < names.size(); k++) {
            String name = names.get(k);
            String[] info = lines(files.readText(HEADS_DIR + "/" + name));
            String tip = emptyToNull(valueOf(info, "commit"));
            if (tip != null) {
                repo.getRefTable().update(name, tip);
            }
            if (!name.equals(Repository.DEFAULT_BRANCH)) {
                pending.add(name);
            }
        }

        boolean progress = true;
        while (!pending.isEmpty() && progress) {
            progress = false;
            int i = 0;
            while (i < pending.size()) {
                String name = pending.get(i);
                String[] info = lines(files.readText(HEADS_DIR + "/" + name));
                String parent = valueOf(info, "parent");
                if (repo.getBranchTree().contains(parent)) {
                    repo.getBranchTree().addBranch(name, parent, emptyToNull(valueOf(info, "fork")));
                    pending.remove(i);
                    progress = true;
                } else {
                    i++;
                }
            }
        }
        if (!pending.isEmpty()) {
            throw corrupt("branch tree");
        }
    }

    private void rebuildBranchLists(Repository repo) {
        BranchTree tree = repo.getBranchTree();
        MyArrayList<String> names = tree.branchNames();
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            BranchTree.BranchNode node = tree.getBranch(name);
            String fork = node.getForkCommitId();
            MyArrayList<String> chain = new MyArrayList<>();
            String id = repo.getRefTable().get(name);
            while (id != null && !id.equals(fork)) {
                chain.add(id);
                Commit commit = repo.findCommit(id);
                if (commit == null) {
                    throw corrupt("missing commit " + id);
                }
                id = commit.hasParent() ? commit.getParentHash() : null;
            }
            for (int k = chain.size() - 1; k >= 0; k--) {
                node.getCommits().addLast(chain.get(k));
            }
        }
    }

    private void loadHead(Repository repo) {
        String text = files.readText(HEAD_FILE).trim();
        if (text.startsWith(REF_PREFIX)) {
            repo.setHeadToBranch(text.substring(REF_PREFIX.length()));
        } else {
            repo.setHeadToCommit(text);
        }
    }

    private void loadStaging(Repository repo) {
        if (!files.exists(STAGING_INDEX)) {
            return;
        }
        String[] list = lines(files.readText(STAGING_INDEX));
        for (String line : list) {
            if (line.isEmpty()) {
                continue;
            }
            String[] parts = line.split("\t", -1);
            if (parts.length < 3) {
                throw corrupt("staging index");
            }
            try {
                ChangeType type = ChangeType.valueOf(parts[0]);
                repo.getStagingArea().put(new StagingEntry(parts[2], type, emptyToNull(parts[1])));
            } catch (IllegalArgumentException e) {
                throw corrupt("staging index");
            }
        }
    }

    private void loadMergeState(Repository repo) {
        if (!files.exists(MERGE_FILE)) {
            return;
        }
        String[] lines = lines(files.readText(MERGE_FILE));
        MergeState state = new MergeState(valueOf(lines, "source"), valueOf(lines, "target"), valueOf(lines, "base"), valueOf(lines, "sourceCommit"));
        for (String line : lines) {
            if (!line.startsWith("conflict\t")) {
                continue;
            }
            String[] parts = line.split("\t", -1);
            if (parts.length < 6) {
                throw corrupt("merge state");
            }
            Conflict conflict = new Conflict(parts[1], emptyToNull(parts[3]), emptyToNull(parts[4]), emptyToNull(parts[5]));
            if (parts[2].equals("1")) {
                conflict.markResolved();
            }
            state.addConflict(conflict);
        }
        repo.setMergeState(state);
    }

    private void saveConfig(Repository repo) {
        String text = "name=" + nullToEmpty(repo.getConfig().getUserName()) + "\n" + "email=" + nullToEmpty(repo.getConfig().getUserEmail()) + "\n" + "remote=" + nullToEmpty(repo.getConfig().getRemotePath()) + "\n";
        files.writeText(CONFIG_FILE, text);
    }

    private void saveBranches(Repository repo) {
        MyArrayList<String> names = repo.getBranchTree().branchNames();
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            BranchTree.BranchNode node = repo.getBranchTree().getBranch(name);
            String parent = node.getParent() == null ? "" : node.getParent().getName();
            String text = "commit=" + nullToEmpty(repo.getRefTable().get(name)) + "\n" + "parent=" + parent + "\n" + "fork=" + nullToEmpty(node.getForkCommitId()) + "\n";
            files.writeText(HEADS_DIR + "/" + name, text);
        }
    }

    private void saveStaging(Repository repo) {
        StringBuilder sb = new StringBuilder();
        MyArrayList<StagingEntry> entries = repo.getStagingArea().getAll();
        for (int i = 0; i < entries.size(); i++) {
            StagingEntry entry = entries.get(i);
            sb.append(entry.getType().name()).append('\t').append(nullToEmpty(entry.getHash())).append('\t').append(entry.getPath()).append('\n');
        }
        files.writeText(STAGING_INDEX, sb.toString());
    }

    private void saveMergeState(Repository repo) {
        if (!repo.hasMergeInProgress()) {
            files.delete(MERGE_FILE);
            return;
        }
        MergeState state = repo.getMergeState();
        StringBuilder sb = new StringBuilder();
        sb.append("source=").append(state.getSourceBranch()).append('\n');
        sb.append("target=").append(state.getTargetBranch()).append('\n');
        sb.append("base=").append(nullToEmpty(state.getBaseCommitId())).append('\n');
        sb.append("sourceCommit=").append(nullToEmpty(state.getSourceCommitId())).append('\n');
        MyArrayList<Conflict> conflicts = state.getConflicts();
        for (int i = 0; i < conflicts.size(); i++) {
            Conflict c = conflicts.get(i);
            sb.append("conflict\t").append(c.getPath()).append('\t').append(c.isResolved() ? "1" : "0").append('\t').append(nullToEmpty(c.getBaseHash())).append('\t').append(nullToEmpty(c.getOursHash())).append('\t').append(nullToEmpty(c.getTheirsHash())).append('\n');
        }
        files.writeText(MERGE_FILE, sb.toString());
    }

    private void checkWorkspacePath(String path) {
        if (path.equals(REPO) || path.startsWith(REPO + "/")) {
            throw new StorageException("Repository folder is not accessible: " + path);
        }
    }

    private String[] lines(String text) {
        return text.split("\n", -1);
    }

    private String valueOf(String[] lines, String key) {
        String prefix = key + "=";
        for (String line : lines) {
            if (line.startsWith(prefix)) {
                return line.substring(prefix.length());
            }
        }
        return "";
    }

    private long parseLong(String text) {
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            throw corrupt("timestamp");
        }
    }

    private String escape(String text) {
        return text.replace("\r", "").replace("\n", "\\n");
    }

    private String unescape(String text) {
        return text.replace("\\n", "\n");
    }

    private String nullToEmpty(String text) {
        return text == null ? "" : text;
    }

    private String emptyToNull(String text) {
        return (text == null || text.isEmpty()) ? null : text;
    }

    private StorageException corrupt(String what) {
        return new StorageException("Repository data is corrupted: " + what);
    }
}