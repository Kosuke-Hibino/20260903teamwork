package jp.ac.meijou.android.a20260903teamwork;

import android.util.Log;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * 【データリポジトリ / Firestore ＆ メモリ両対応データ管理クラス】
 * Firebase Firestore (リアルタイムDB) と直接連携。
 * 料理の国 (country) と投稿者の国 (userCountry) の両方に対応した国別フィルター機能を保持
 */
public class FirebaseRepository {

    private static final String TAG = "FirebaseRepository";
    private static FirebaseRepository instance;
    private final List<Post> dummyPosts = new ArrayList<>();
    private User currentUser;

    private FirebaseFirestore firestore;
    private boolean isFirebaseAvailable = false;

    private FirebaseRepository() {
        initFirebaseIfPossible();
        initDummyData();
        seedSamplePostsToFirestore();
        fetchPostsFromFirestore();
    }

    /**
     * Firebase の初期化試行（google-services.json 配置時に自動有効化）
     */
    private void initFirebaseIfPossible() {
        try {
            firestore = FirebaseFirestore.getInstance();
            isFirebaseAvailable = true;
            Log.d(TAG, "Firebase Firestore initialized successfully!");
        } catch (Exception e) {
            isFirebaseAvailable = false;
            Log.w(TAG, "Firebase not initialized (google-services.json missing). Running in memory mode.", e);
        }
    }

    /**
     * シングルトンインスタンスの取得
     */
    public static synchronized FirebaseRepository getInstance() {
        if (instance == null) {
            instance = new FirebaseRepository();
        }
        return instance;
    }

    /**
     * Firestore から投稿一覧をリアルタイムマージ・取得（初期サンプル投稿を消さずに保持＆同期）
     */
    public void fetchPostsFromFirestore() {
        if (!isFirebaseAvailable || firestore == null) return;

        try {
            firestore.collection("posts")
                    .addSnapshotListener((value, error) -> {
                        if (error != null || value == null) return;
                        List<Post> fetchedList = new ArrayList<>();
                        for (DocumentSnapshot doc : value.getDocuments()) {
                            try {
                                Post p = doc.toObject(Post.class);
                                if (p != null && p.getId() != null) {
                                    fetchedList.add(p);
                                }
                            } catch (Exception e) {
                                Log.e(TAG, "Failed to parse post document: " + doc.getId(), e);
                            }
                        }
                        if (!fetchedList.isEmpty()) {
                            for (Post fetched : fetchedList) {
                                boolean exists = false;
                                for (int i = 0; i < dummyPosts.size(); i++) {
                                    if (fetched.getId().equals(dummyPosts.get(i).getId())) {
                                        dummyPosts.set(i, fetched);
                                        exists = true;
                                        break;
                                    }
                                }
                                if (!exists) {
                                    dummyPosts.add(0, fetched);
                                }
                            }
                        } else {
                            seedSamplePostsToFirestore();
                        }
                    });
        } catch (Exception e) {
            Log.e(TAG, "Failed to fetch from Firestore", e);
        }
    }

    /**
     * サンプル投稿データを Firestore へ直接書き込み・同期（例データをFirestoreへ一括追加）
     */
    public void seedSamplePostsToFirestore() {
        if (!isFirebaseAvailable || firestore == null) return;
        for (Post p : dummyPosts) {
            try {
                firestore.collection("posts").document(p.getId()).set(p);
            } catch (Exception e) {
                Log.e(TAG, "Failed to seed post to Firestore: " + p.getId(), e);
            }
        }
    }

    /**
     * 初期ダミー投稿データおよびサンプル（英語レシピ含む）の作成
     */
    private void initDummyData() {
        currentUser = null;

        List<SnsAccount> snsList1 = Arrays.asList(
                new SnsAccount("Instagram", "https://instagram.com"),
                new SnsAccount("X (旧Twitter)", "https://x.com")
        );

        List<SnsAccount> snsList2 = Arrays.asList(
                new SnsAccount("X (旧Twitter)", "https://x.com")
        );

        List<SnsAccount> snsList3 = Arrays.asList(
                new SnsAccount("Instagram", "https://instagram.com"),
                new SnsAccount("YouTube", "https://youtube.com")
        );

        List<SnsAccount> snsList4 = Arrays.asList(
                new SnsAccount("Instagram", "https://instagram.com")
        );

        Post p1 = new Post(
                "p1", "u1", "国際シェフ", "日本 🇯🇵",
                snsList1,
                "本格ナポリピッツァ 🍕", new ArrayList<>(),
                "・強力粉 250g\n・水 160ml\n・ドライイースト 3g\n・塩 5g\n・トマトソース 100g\n・モッツァレラ 100g",
                "1. 生地を捏ねて2時間発酵させる。\n2. 丸く伸ばしてソースとチーズを乗せる。\n3. 最高温のオーブンで5〜7分焼き上げる。",
                "イタリアで食べた本場のピッツァを再現したくて何度も試作しました！生地のモチモチ感が最高です。",
                "イタリア 🇮🇹", System.currentTimeMillis()
        );
        p1.setCookingTime("30分 ⏱️");
        p1.setDifficulty("本格的 ★★★");
        p1.setLikeCount(12);
        p1.addComment(new Comment("c1", "サクラ", "日本 🇯🇵", "すごく美味しそう！生地の焼き加減が本格的ですね！", System.currentTimeMillis() - 100000));

        Post p2 = new Post(
                "p2", "u2", "Marco", "イタリア 🇮🇹",
                snsList2,
                "自家製カルボナーラ", new ArrayList<>(),
                "・スパゲッティ 100g\n・グアンチャーレ 50g\n・卵黄 2個\n・ペコリーノチーズ 30g\n・黒胡椒 適量",
                "1. グアンチャーレをカリカリになるまで炒める。\n2. 卵黄とチーズ、黒胡椒を混ぜ合わせておく。\n3. 茹でたパスタと炒めたお肉、卵液を素早く和える。",
                "生クリームを使わない伝統的なローマ風カルボナーラです。簡単で本当に美味しいです！",
                "イタリア 🇮🇹", System.currentTimeMillis() - 3600000
        );
        p2.setCookingTime("15分 ⏱️");
        p2.setDifficulty("普通 ★★☆");
        p2.setLikeCount(28);

        Post p3 = new Post(
                "p3", "u3", "サクラ", "日本 🇯🇵",
                snsList3,
                "手作りタコス 🌮", new ArrayList<>(),
                "・トウモロコシ粉 150g\n・牛ひき肉 200g\n・アボカド 1個\n・トマト・サルサ 適量",
                "1. トルティーヤ生地を捏ねてフライパンで焼く。\n2. タコスパイスでひき肉を炒める。\n3. アボカドでワカモレを作る。",
                "メキシコ旅行で出会ったタコスに魅了されておうちで作るようになりました！サルサの酸味が爽やかです。",
                "メキシコ 🇲🇽", System.currentTimeMillis() - 7200000
        );
        p3.setCookingTime("30分 ⏱️");
        p3.setDifficulty("普通 ★★☆");
        p3.setLikeCount(45);

        // Google自動翻訳動作確認用の英語サンプル投稿
        Post p4 = new Post(
                "p4", "u4", "Alex Chef", "アメリカ 🇺🇸",
                snsList4,
                "Authentic Pad Thai (Thai Stir-Fried Noodles) 🇹🇭", new ArrayList<>(),
                "・200g Flat rice noodles\n・100g Tofu or Fresh Shrimp\n・2 tbsp Pad Thai tamarind sauce\n・1 Egg\n・Crushed peanuts & Bean sprouts",
                "1. Soak rice noodles in warm water for 20 minutes.\n2. Stir-fry shrimp, tofu, and scrambled egg in a hot wok.\n3. Add noodles and Pad Thai sauce, toss well for 3 minutes.\n4. Serve hot with crushed peanuts and fresh bean sprouts!",
                "I learned this authentic Pad Thai recipe during my travel to Bangkok! The balance of sweet, sour, and savory flavours is fantastic. Enjoy cooking!",
                "タイ 🇹🇭", System.currentTimeMillis() - 14400000
        );
        p4.setCookingTime("15分 ⏱️");
        p4.setDifficulty("簡単 ★☆☆");
        p4.setLikeCount(62);
        p4.addComment(new Comment("c2", "Marco", "イタリア 🇮🇹", "Looks delicious! I love Thai food!", System.currentTimeMillis() - 5000000));

        dummyPosts.add(p1);
        dummyPosts.add(p2);
        dummyPosts.add(p3);
        dummyPosts.add(p4);
    }

    /**
     * 🎲 料理ガチャ機能用（全投稿からランダムで1件を取得）
     */
    public Post getRandomPost() {
        if (dummyPosts.isEmpty()) return null;
        Random random = new Random();
        return dummyPosts.get(random.nextInt(dummyPosts.size()));
    }

    /**
     * ユーザーが名前と居住国を登録済みかの判定
     */
    public boolean isUserRegistered() {
        return currentUser != null && currentUser.getName() != null && !currentUser.getName().trim().isEmpty()
                && currentUser.getCountry() != null && !currentUser.getCountry().trim().isEmpty();
    }

    public List<Post> getPosts() {
        return new ArrayList<>(dummyPosts);
    }

    /**
     * 特定のユーザーIDが作成した投稿のみを抽出（マイページ管理用）
     */
    public List<Post> getPostsByUserId(String userId) {
        List<Post> result = new ArrayList<>();
        if (userId == null) return result;
        for (Post p : dummyPosts) {
            if (userId.equals(p.getUserId())) {
                result.add(p);
            }
        }
        return result;
    }

    public List<Post> filterPosts(String query, String country, boolean onlySaved) {
        return filterAndSortPosts(query, country, "", "", onlySaved, 0);
    }

    public List<Post> filterAndSortPosts(String query, String country, boolean onlySaved, int sortOption) {
        return filterAndSortPosts(query, country, "", "", onlySaved, sortOption);
    }

    /**
     * キーワード検索、国別（料理の国 p.getCountry() または 投稿者の国 p.getUserCountry()）、調理時間、難易度、保存フィルター、並び替えの統合クエリ処理
     */
    public List<Post> filterAndSortPosts(String query, String country, String cookingTimeFilter, String difficultyFilter, boolean onlySaved, int sortOption) {
        List<Post> result = new ArrayList<>();
        for (Post p : dummyPosts) {
            if (onlySaved && !p.isSaved()) {
                continue;
            }

            // 国名マッチ（料理の国 p.getCountry() または 投稿者の国 p.getUserCountry() の両方でヒット対応）
            boolean isAllCountry = country == null || country.isEmpty()
                    || country.contains("すべて") || country.contains("All");

            boolean matchCountry = isAllCountry;
            if (!isAllCountry) {
                String dishC = p.getCountry() != null ? p.getCountry() : "";
                String userC = p.getUserCountry() != null ? p.getUserCountry() : "";

                if (country.contains("日本") || country.contains("Japan")) {
                    matchCountry = dishC.contains("日本") || dishC.contains("Japan") || userC.contains("日本") || userC.contains("Japan");
                } else if (country.contains("イタリア") || country.contains("Italy")) {
                    matchCountry = dishC.contains("イタリア") || dishC.contains("Italy") || userC.contains("イタリア") || userC.contains("Italy");
                } else if (country.contains("フランス") || country.contains("France")) {
                    matchCountry = dishC.contains("フランス") || dishC.contains("France") || userC.contains("フランス") || userC.contains("France");
                } else if (country.contains("中国") || country.contains("China")) {
                    matchCountry = dishC.contains("中国") || dishC.contains("China") || userC.contains("中国") || userC.contains("China");
                } else if (country.contains("韓国") || country.contains("Korea")) {
                    matchCountry = dishC.contains("韓国") || dishC.contains("Korea") || userC.contains("韓国") || userC.contains("Korea");
                } else if (country.contains("メキシコ") || country.contains("Mexico")) {
                    matchCountry = dishC.contains("メキシコ") || dishC.contains("Mexico") || userC.contains("メキシコ") || userC.contains("Mexico");
                } else if (country.contains("インド") || country.contains("India")) {
                    matchCountry = dishC.contains("インド") || dishC.contains("India") || userC.contains("インド") || userC.contains("India");
                } else if (country.contains("タイ") || country.contains("Thailand")) {
                    matchCountry = dishC.contains("タイ") || dishC.contains("Thailand") || userC.contains("タイ") || userC.contains("Thailand");
                } else if (country.contains("アメリカ") || country.contains("USA")) {
                    matchCountry = dishC.contains("アメリカ") || dishC.contains("USA") || userC.contains("アメリカ") || userC.contains("USA");
                } else {
                    String queryLower = country.toLowerCase();
                    matchCountry = dishC.toLowerCase().contains(queryLower) || userC.toLowerCase().contains(queryLower);
                }
            }

            // 調理時間マッチ（日英吸収）
            boolean isAllTime = cookingTimeFilter == null || cookingTimeFilter.isEmpty()
                    || cookingTimeFilter.contains("指定なし") || cookingTimeFilter.contains("Any") || cookingTimeFilter.contains("すべて") || cookingTimeFilter.contains("All");
            boolean matchTime = isAllTime || (p.getCookingTime() != null && !p.getCookingTime().isEmpty());

            // 難易度マッチ（日英吸収）
            boolean isAllDiff = difficultyFilter == null || difficultyFilter.isEmpty()
                    || difficultyFilter.contains("指定なし") || difficultyFilter.contains("Any") || difficultyFilter.contains("すべて") || difficultyFilter.contains("All");
            boolean matchDiff = isAllDiff || (p.getDifficulty() != null && !p.getDifficulty().isEmpty());

            // クエリ検索マッチ
            boolean matchQuery = query == null || query.isEmpty()
                    || (p.getTitle() != null && p.getTitle().toLowerCase().contains(query.toLowerCase()))
                    || (p.getIngredients() != null && p.getIngredients().toLowerCase().contains(query.toLowerCase()))
                    || (p.getSteps() != null && p.getSteps().toLowerCase().contains(query.toLowerCase()))
                    || (p.getEpisode() != null && p.getEpisode().toLowerCase().contains(query.toLowerCase()))
                    || (p.getUserName() != null && p.getUserName().toLowerCase().contains(query.toLowerCase()));

            if (matchCountry && matchTime && matchDiff && matchQuery) {
                result.add(p);
            }
        }

        // 並び替えロジック
        if (sortOption == 0) { // 新しい順
            result.sort((p1, p2) -> Long.compare(p2.getCreatedAt(), p1.getCreatedAt()));
        } else if (sortOption == 1) { // 古い順
            result.sort((p1, p2) -> Long.compare(p1.getCreatedAt(), p2.getCreatedAt()));
        } else if (sortOption == 2) { // いいねの多い順
            result.sort((p1, p2) -> Integer.compare(p2.getLikeCount(), p1.getLikeCount()));
        } else if (sortOption == 3) { // 保存の多い順
            result.sort((p1, p2) -> Boolean.compare(p2.isSaved(), p1.isSaved()));
        }

        return result;
    }

    /**
     * 新規投稿の追加 (Firestore連動)
     */
    public void addPost(Post post) {
        dummyPosts.add(0, post);

        if (isFirebaseAvailable && firestore != null && post != null && post.getId() != null) {
            try {
                firestore.collection("posts").document(post.getId()).set(post);
            } catch (Exception e) {
                Log.e(TAG, "Failed to save post to Firestore", e);
            }
        }
    }

    /**
     * 既存投稿（いいね、保存、コメント、編集内容）の更新 (Firestore連動)
     */
    public void updatePost(Post updatedPost) {
        if (updatedPost == null || updatedPost.getId() == null) return;
        for (int i = 0; i < dummyPosts.size(); i++) {
            if (updatedPost.getId().equals(dummyPosts.get(i).getId())) {
                dummyPosts.set(i, updatedPost);
                break;
            }
        }

        if (isFirebaseAvailable && firestore != null) {
            try {
                firestore.collection("posts").document(updatedPost.getId()).set(updatedPost);
            } catch (Exception e) {
                Log.e(TAG, "Failed to update post on Firestore", e);
            }
        }
    }

    /**
     * 投稿の削除処理 (Firestore連動)
     */
    public void deletePost(String postId) {
        if (postId == null) return;
        dummyPosts.removeIf(p -> postId.equals(p.getId()));

        if (isFirebaseAvailable && firestore != null) {
            try {
                firestore.collection("posts").document(postId).delete();
            } catch (Exception e) {
                Log.e(TAG, "Failed to delete post from Firestore", e);
            }
        }
    }

    /**
     * ユーザーがプロフィール（名前・居住国）を変更した際、過去に自身が作成したすべての投稿の投稿者名・居住国も一括連動更新する処理 (Firestore同期)
     */
    public void updateUserPostsInfo(User user) {
        if (user == null) return;
        String targetName = user.getName() != null ? user.getName() : "";
        String targetCountry = user.getCountry() != null ? user.getCountry() : "";

        for (Post p : dummyPosts) {
            if ("u1".equals(p.getUserId()) || (user.getId() != null && user.getId().equals(p.getUserId()))) {
                p.setUserName(targetName);
                p.setUserCountry(targetCountry);
                p.setUserSnsAccounts(user.getSnsAccounts());
                updatePost(p);
            }
        }

        if (isFirebaseAvailable && firestore != null && user.getId() != null) {
            try {
                firestore.collection("users").document(user.getId()).set(user);
            } catch (Exception e) {
                Log.e(TAG, "Failed to save user on Firestore", e);
            }
        }
    }

    public User getCurrentUser() {
        if (currentUser == null) {
            currentUser = new User("u1", "", "", "", new ArrayList<>());
        }
        return currentUser;
    }

    public void setCurrentUser(User user) {
        this.currentUser = user;
    }
}