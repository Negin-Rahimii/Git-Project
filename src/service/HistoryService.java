package service;

import core.*;
import datastructures.*;
import exceptions.*;
import java.time.*;
import java.time.format.DateTimeFormatter;

public class HistoryService {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());
    private final RepositoryContext context;
    private final CommitResolver resolver;
    public HistoryService(RepositoryContext context, CommitResolver resolver) {
        this.context = context;
        this.resolver = resolver;
    }

    public String log() {
        Repository repo = context.requireRepository();
        if (!repo.hasAnyCommit()) {
            return "No commits yet";
        }
        StringBuilder sb = new StringBuilder();
        if (repo.isDetached()) {
            logDetached(repo, sb);
        } else {
            logBranch(repo, sb);
        }
        return sb.toString().trim();
    }

    public String show(String rawId) {
        Repository repo = context.requireRepository();
        if (!repo.hasAnyCommit()) {
            throw new NoCommitsYetException();
        }
        Commit commit = resolver.resolve(repo, rawId);
        Commit parent = commit.hasParent() ? repo.findCommit(commit.getParentHash()) : null;
        StringBuilder sb = new StringBuilder();
        sb.append("commit ").append(commit.getHash()).append('\n');
        sb.append("Author: ").append(commit.getAuthor()).append('\n');
        sb.append("Date:   ").append(FORMAT.format(Instant.ofEpochMilli(commit.getTimestamp()))).append('\n');
        sb.append("Parent: ").append(commit.hasParent() ? commit.getParentHash() : "none").append('\n');
        sb.append("Message: ").append(commit.getMessage()).append('\n');
        sb.append("Changed files:\n");
        boolean any = false;
        MyArrayList<TrackedFile> files = commit.getFiles().values();
        for (int i = 0; i < files.size(); i++) {
            TrackedFile file = files.get(i);
            if (file.isPointer()) {
                continue;
            }
            boolean existed = parent != null && parent.getFiles().containsKey(file.getPath());
            sb.append("    ").append(existed ? "modified: " : "added: ").append(file.getPath()).append('\n');
            any = true;
        }
        if (parent != null) {
            MyArrayList<String> oldPaths = parent.getFiles().keys();
            for (int i = 0; i < oldPaths.size(); i++) {
                if (!commit.getFiles().containsKey(oldPaths.get(i))) {
                    sb.append("    deleted: ").append(oldPaths.get(i)).append('\n');
                    any = true;
                }
            }
        }
        if (!any) {
            sb.append("    (none)\n");
        }
        return sb.toString().trim();
    }

    public String search(String keyword) {
        Repository repo = context.requireRepository();
        String needle = keyword == null ? "" : keyword.trim().toLowerCase();
        if (needle.isEmpty()) {
            throw new InvalidInputException("Keyword must not be empty");
        }
        MyPriorityQueue<SearchResult> queue = new MyPriorityQueue<>();
        MyArrayList<Commit> all = repo.getCommits().values();
        for (int i = 0; i < all.size(); i++) {
            Commit commit = all.get(i);
            int score = countOccurrences(commit.getMessage().toLowerCase(), needle);
            if (score > 0) {
                queue.add(new SearchResult(commit, score));
            }
        }
        if (queue.isEmpty()) {
            return "No results";
        }
        StringBuilder sb = new StringBuilder();
        while (!queue.isEmpty()) {
            SearchResult result = queue.poll();
            sb.append("commit ").append(result.getCommit().getHash()).append(" (score ").append(result.getScore()).append(")\n");
            sb.append("    ").append(result.getCommit().getMessage()).append("\n\n");
        }
        return sb.toString().trim();
    }

    private int countOccurrences(String text, String needle) {
        int count = 0;
        int index = text.indexOf(needle);
        while (index != -1) {
            count++;
            index = text.indexOf(needle, index + needle.length());
        }
        return count;
    }

    private void logDetached(Repository repo, StringBuilder sb) {
        String id = repo.getHeadValue();
        while (id != null) {
            Commit commit = appendCommit(repo, sb, id);
            id = commit.hasParent() ? commit.getParentHash() : null;
        }
    }

    private void logBranch(Repository repo, StringBuilder sb) {
        BranchTree.BranchNode owner = repo.getBranchTree().getBranch(repo.getCurrentBranch());
        MyLinkedList.Node<String> cursor = owner.getCommits().getTailNode();
        while (true) {
            while (cursor != null) {
                appendCommit(repo, sb, cursor.getValue());
                cursor = cursor.getPrev();
            }
            String fork = owner.getForkCommitId();
            if (fork == null) {
                break;
            }
            BranchTree.BranchNode ancestor = owner.getParent();
            cursor = null;
            while (ancestor != null) {
                cursor = findNode(ancestor.getCommits(), fork);
                if (cursor != null) {
                    break;
                }
                ancestor = ancestor.getParent();
            }
            if (cursor == null) {
                break;
            }
            owner = ancestor;
        }
    }

    private MyLinkedList.Node<String> findNode(MyLinkedList<String> list, String id) {
        MyLinkedList.Node<String> current = list.getTailNode();
        while (current != null) {
            if (current.getValue().equals(id)) {
                return current;
            }
            current = current.getPrev();
        }
        return null;
    }

    private Commit appendCommit(Repository repo, StringBuilder sb, String id) {
        Commit commit = repo.findCommit(id);
        if (commit == null) {
            throw new CommitNotFoundException(id);
        }
        sb.append("commit ").append(commit.getHash()).append(' ').append(commit.getAuthor()).append(' ').append(FORMAT.format(Instant.ofEpochMilli(commit.getTimestamp()))).append('\n');
        sb.append("    ").append(commit.getMessage()).append("\n\n");
        return commit;
    }
}