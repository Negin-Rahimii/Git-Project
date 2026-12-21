package core;

public class PullRequest {
    private final int id;
    private final String title;
    private final String sourceBranch;
    private final String targetBranch;
    private PullRequestStatus status;
    public PullRequest(int id, String title, String sourceBranch, String targetBranch) {
        this.id = id;
        this.title = title;
        this.sourceBranch = sourceBranch;
        this.targetBranch = targetBranch;
        this.status = PullRequestStatus.OPEN;
    }
    public PullRequest(int id, String title, String sourceBranch, String targetBranch, PullRequestStatus status) {
        this.id = id;
        this.title = title;
        this.sourceBranch = sourceBranch;
        this.targetBranch = targetBranch;
        this.status = status;
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getSourceBranch() {
        return sourceBranch;
    }

    public String getTargetBranch() {
        return targetBranch;
    }

    public PullRequestStatus getStatus() {
        return status;
    }

    public void setStatus(PullRequestStatus status) {
        this.status = status;
    }

    public boolean isOpen() {
        return status == PullRequestStatus.OPEN;
    }
}