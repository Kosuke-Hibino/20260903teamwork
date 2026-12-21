package jp.ac.meijou.android.a20260903teamwork;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Post implements Serializable {
    private String id;
    private String userId;
    private String userName;
    private String userCountry;
    private List<SnsAccount> userSnsAccounts = new ArrayList<>();
    private String title;
    private List<String> imageUrls = new ArrayList<>();
    private String ingredients;
    private String steps;
    private String episode;
    private String country;
    private String cookingTime = "";
    private String difficulty = "";
    private long createdAt;
    private boolean isLiked = false;
    private boolean isSaved = false;
    private int likeCount = 0;
    private List<Comment> comments = new ArrayList<>();

    public Post() {
        // Required for Firestore deserialization
    }

    public Post(String id, String userId, String userName, String userCountry,
                List<SnsAccount> userSnsAccounts, String title,
                List<String> imageUrls, String ingredients, String steps, String episode,
                String country, long createdAt) {
        this.id = id;
        this.userId = userId;
        this.userName = userName;
        this.userCountry = userCountry;
        if (userSnsAccounts != null) {
            this.userSnsAccounts = userSnsAccounts;
        }
        this.title = title;
        if (imageUrls != null) {
            this.imageUrls = imageUrls;
        }
        this.ingredients = ingredients;
        this.steps = steps;
        this.episode = episode;
        this.country = country;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getUserCountry() { return userCountry; }
    public void setUserCountry(String userCountry) { this.userCountry = userCountry; }

    public List<SnsAccount> getUserSnsAccounts() { return userSnsAccounts; }
    public void setUserSnsAccounts(List<SnsAccount> userSnsAccounts) { this.userSnsAccounts = userSnsAccounts; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public List<String> getImageUrls() { return imageUrls; }
    public void setImageUrls(List<String> imageUrls) { this.imageUrls = imageUrls; }

    public String getImageUrl() {
        if (imageUrls != null && !imageUrls.isEmpty()) {
            return imageUrls.get(0);
        }
        return "";
    }

    public void setImageUrl(String url) {
        if (this.imageUrls == null) {
            this.imageUrls = new ArrayList<>();
        }
        this.imageUrls.clear();
        if (url != null && !url.isEmpty()) {
            this.imageUrls.add(url);
        }
    }

    public String getIngredients() { return ingredients; }
    public void setIngredients(String ingredients) { this.ingredients = ingredients; }

    public String getSteps() { return steps; }
    public void setSteps(String steps) { this.steps = steps; }

    public String getEpisode() { return episode; }
    public void setEpisode(String episode) { this.episode = episode; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public String getCookingTime() { return cookingTime; }
    public void setCookingTime(String cookingTime) { this.cookingTime = cookingTime; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public boolean isLiked() { return isLiked; }
    public void setLiked(boolean liked) { isLiked = liked; }

    public boolean isSaved() { return isSaved; }
    public void setSaved(boolean saved) { isSaved = saved; }

    public int getLikeCount() { return likeCount; }
    public void setLikeCount(int likeCount) { this.likeCount = likeCount; }

    public List<Comment> getComments() { return comments; }
    public void setComments(List<Comment> comments) { this.comments = comments; }

    public void addComment(Comment comment) {
        if (comments == null) {
            comments = new ArrayList<>();
        }
        comments.add(comment);
    }

    public String getPrimarySnsPlatform() {
        if (userSnsAccounts != null && !userSnsAccounts.isEmpty()) {
            return userSnsAccounts.get(0).getPlatform();
        }
        return "未設定";
    }
}