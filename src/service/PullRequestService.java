package service;

import algorithms.LcaFinder;
import core.*;
import datastructures.MyArrayList;
import exceptions.*;
import storage.RepositoryStore;

public class PullRequestService {
    private final RepositoryContext context;
    private final LcaFinder lcaFinder = new LcaFinder();
    public PullRequestService(RepositoryContext context) {
        this.context = context;
    }

    public String create(String source, String target, String title) {
        if (title == null || title.trim().isEmpty()) {
            throw new InvalidInputException("Pull request title must not be empty");
        }
        if (source.equals(target)) {
            throw new InvalidInputException("Source and target branches must be different");
        }
        RepositoryStore remote = openRemote();
        Repository remoteRepo = remote.load();
        String sourceTip = remoteRepo.getRefTable().get(source);
        String targetTip = remoteRepo.getRefTable().get(target);
        if (sourceTip == null) {
            throw new RemoteException("Branch '" + source + "' is not pushed to remote");
        }
        if (targetTip == null) {
            throw new RemoteException("Branch '" + target + "' is not pushed to remote");
        }

        MyArrayList<PullRequest> all = remote.loadPullRequests();
        int maxId = 0;
        for (int i = 0; i < all.size(); i++) {
            PullRequest existing = all.get(i);
            if (existing.isOpen()) {
                throw new RemoteException("Another pull request is already open (#" + existing.getId() + ")");
            }
            if (existing.getId() > maxId) {
                maxId = existing.getId();
            }
        }
        if (!lcaFinder.isAncestor(remoteRepo, sourceTip, targetTip)) {
            throw new RemoteException("Target branch has new commits since '" + source + "' was created. Merge locally and push instead");
        }
        PullRequest request = new PullRequest(maxId + 1, title, source, target);
        remote.savePullRequest(request);
        return "Pull request #" + request.getId() + " created (" + source + " -> " + target + ")";
    }

    public String list() {
        RepositoryStore remote = openRemote();
        MyArrayList<PullRequest> all = remote.loadPullRequests();
        if (all.isEmpty()) {
            return "No pull requests";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < all.size(); i++) {
            PullRequest r = all.get(i);
            sb.append('#').append(r.getId()).append(" [").append(r.getStatus().name()).append("] ").append(r.getTitle()).append(" (").append(r.getSourceBranch()).append(" -> ").append(r.getTargetBranch()).append(")\n");
        }
        return sb.toString().trim();
    }

    public String reject(String idText) {
        RepositoryStore remote = openRemote();
        PullRequest request = find(remote.loadPullRequests(), parseId(idText));
        if (!request.isOpen()) {
            throw new RemoteException("Pull request #" + request.getId() + " is not open");
        }
        request.setStatus(PullRequestStatus.REJECTED);
        remote.savePullRequest(request);
        return "Pull request #" + request.getId() + " rejected";
    }

    public String accept(String idText) {
        RepositoryStore remote = openRemote();
        PullRequest request = find(remote.loadPullRequests(), parseId(idText));
        if (!request.isOpen()) {
            throw new RemoteException("Pull request #" + request.getId() + " is not open");
        }
        Repository remoteRepo = remote.load();
        String sourceTip = remoteRepo.getRefTable().get(request.getSourceBranch());
        String targetTip = remoteRepo.getRefTable().get(request.getTargetBranch());
        if (sourceTip == null || targetTip == null) {
            throw new RemoteException("A branch of this pull request no longer exists on remote");
        }
        if (!lcaFinder.isAncestor(remoteRepo, sourceTip, targetTip)) {
            throw new RemoteException("Fast-forward is not possible: target branch has new commits");
        }
        remoteRepo.getRefTable().update(request.getTargetBranch(), sourceTip);
        remote.saveState(remoteRepo);
        request.setStatus(PullRequestStatus.MERGED);
        remote.savePullRequest(request);
        return "Pull request #" + request.getId() + " merged: '" + request.getTargetBranch() + "' now points to " + sourceTip.substring(0, 7);
    }

    private RepositoryStore openRemote() {
        String path = context.requireRemotePath();
        RepositoryStore remote = context.openStore(path);
        if (!remote.isInitialized()) {
            throw new RemoteException("Remote repository not found: " + path);
        }
        return remote;
    }

    private int parseId(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new InvalidInputException("Pull request id must be a number: " + text);
        }
    }

    private PullRequest find(MyArrayList<PullRequest> all, int id) {
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getId() == id) {
                return all.get(i);
            }
        }
        throw new InvalidInputException("Pull request not found: #" + id);
    }
}