package jp.ac.meijou.android.a20260903teamwork.model;

import java.util.ArrayList;
import java.util.List;

public class UserProfile {
    public String uid = "";
    public String displayName = "";
    public String bio = "";
    public String homeCountryCode = "";
    public String residenceCountryCode = "";
    public String photoUrl = "";
    public List<String> languages = new ArrayList<>();
    public List<String> interestedCountryCodes = new ArrayList<>();
    public List<String> interestedFoodCultures = new ArrayList<>();
    public List<String> excludedCountryCodes = new ArrayList<>();
    public boolean excludeHomeCountry;
    public boolean onboardingCompleted;
}
