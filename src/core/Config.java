package core;

public class Config {
    private String userName;
    private String userEmail;
    private String remotePath;
    public Config() {
        this.userName = null;
        this.userEmail = null;
        this.remotePath = null;
    }

    public void setUser(String name, String email) {
        this.userName = name;
        this.userEmail = email;
    }

    public void setRemotePath(String remotePath) {
        this.remotePath = remotePath;
    }

    public String getUserName() {
        return userName;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public String getRemotePath() {
        return remotePath;
    }

    public boolean isUserRegistered() {
        return userName != null && userEmail != null;
    }

    public boolean hasRemote() {
        return remotePath != null && !remotePath.isEmpty();
    }

    public String authorString() {
        return userName + " <" + userEmail + ">";
    }
}