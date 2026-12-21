package service;

import core.*;
import datastructures.*;
import exceptions.CommitNotFoundException;
import java.time.*;
import java.time.format.DateTimeFormatter;

public class HistoryService {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());
    private final RepositoryContext context;
    public HistoryService(RepositoryContext context) {
        this.context = context;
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
