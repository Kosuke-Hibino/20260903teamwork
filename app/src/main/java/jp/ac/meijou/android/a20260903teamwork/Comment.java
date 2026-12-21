package jp.ac.meijou.android.a20260903teamwork;

import java.io.Serializable;

public class Comment implements Serializable {
    private String id;
    private String userName;
    private String userCountry;
    private String commentText;
    private long createdAt;

    public Comment() {
        // Required for deserialization
    }

    public Comment(String id, String userName, String userCountry, String commentText, long createdAt) {
        this.id = id;
        this.userName = userName;
        this.userCountry = userCountry;
        this.commentText = commentText;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getUserCountry() { return userCountry; }
    public void setUserCountry(String userCountry) { this.userCountry = userCountry; }

    public String getCommentText() { return commentText; }
    public void setCommentText(String commentText) { this.commentText = commentText; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}