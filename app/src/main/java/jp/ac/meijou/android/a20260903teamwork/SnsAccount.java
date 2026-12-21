package jp.ac.meijou.android.a20260903teamwork;

import java.io.Serializable;

public class SnsAccount implements Serializable {
    private String platform;
    private String url;

    public SnsAccount() {
        // Required for deserialization
    }

    public SnsAccount(String platform, String url) {
        this.platform = platform;
        this.url = url;
    }

    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
}