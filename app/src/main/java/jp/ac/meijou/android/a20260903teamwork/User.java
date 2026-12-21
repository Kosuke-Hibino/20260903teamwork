package jp.ac.meijou.android.a20260903teamwork;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class User implements Serializable {
    private String id;
    private String name;
    private String country;
    private String iconUrl;
    private List<SnsAccount> snsAccounts = new ArrayList<>();

    public User() {
        // Required for deserialization
    }

    public User(String id, String name, String country, String iconUrl, List<SnsAccount> snsAccounts) {
        this.id = id;
        this.name = name;
        this.country = country;
        this.iconUrl = iconUrl;
        if (snsAccounts != null) {
            this.snsAccounts = snsAccounts;
        }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public String getIconUrl() { return iconUrl; }
    public void setIconUrl(String iconUrl) { this.iconUrl = iconUrl; }

    public List<SnsAccount> getSnsAccounts() { return snsAccounts; }
    public void setSnsAccounts(List<SnsAccount> snsAccounts) { this.snsAccounts = snsAccounts; }

    public String getPrimarySnsPlatform() {
        if (snsAccounts != null && !snsAccounts.isEmpty()) {
            return snsAccounts.get(0).getPlatform();
        }
        return "未登録";
    }
}