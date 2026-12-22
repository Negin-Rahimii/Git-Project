package service;

import core.Commit;

public class SearchResult implements Comparable<SearchResult> {
    private final Commit commit;
    private final int score;
    public SearchResult(Commit commit, int score) {
        this.commit = commit;
        this.score = score;
    }

    public Commit getCommit() {
        return commit;
    }

    public int getScore() {
        return score;
    }

    @Override
    public int compareTo(SearchResult other) {
        if (score != other.score) {
            return score > other.score ? 1 : -1;
        }
        long a = commit.getTimestamp();
        long b = other.commit.getTimestamp();
        if (a != b) {
            return a > b ? 1 : -1;
        }
        return 0;
    }
}