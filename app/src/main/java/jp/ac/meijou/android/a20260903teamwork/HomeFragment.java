package jp.ac.meijou.android.a20260903teamwork;

import android.content.Intent;
import com.bumptech.glide.Glide;
import jp.ac.meijou.android.a20260903teamwork.data.StorageRepository;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;


import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

import jp.ac.meijou.android.a20260903teamwork.data.LikeRepository;
import jp.ac.meijou.android.a20260903teamwork.data.PostRepository;
import jp.ac.meijou.android.a20260903teamwork.data.UserRepository;
import jp.ac.meijou.android.a20260903teamwork.databinding.FragmentHomeBinding;
import jp.ac.meijou.android.a20260903teamwork.databinding.ItemSearchHistoryBinding;
import jp.ac.meijou.android.a20260903teamwork.databinding.SheetFilterBinding;
import jp.ac.meijou.android.a20260903teamwork.model.FoodPostSummary;
import jp.ac.meijou.android.a20260903teamwork.util.CountryNames;

public class HomeFragment extends Fragment {
    private static final int PAGE_SIZE = 20;
    private final PostRepository posts = new PostRepository();
    private final List<FoodPostSummary> loaded = new ArrayList<>();
    private final List<DocumentSnapshot> profiles = new ArrayList<>();
    private boolean profilesLoaded, morePeople;
    private DishOrder order = DishOrder.NEWEST;
    private final java.util.Map<String, DishOrder.Rating> scores = new java.util.HashMap<>();
    private com.google.android.material.bottomsheet.BottomSheetDialog filterSheet;
    private SheetFilterBinding filter;
    private String sheetCountry = "";
    private FragmentHomeBinding binding;
    private PostAdapter dishes;
    private SearchUserAdapter people;
    private SearchHistory history;
    private SearchTranslations translations;
    private final Runnable applyTranslations = this::applyTranslations;
    private boolean editing, requestingProfiles;
    private int profileRequest;
    private String appliedQuery = "";
    private final androidx.activity.OnBackPressedCallback searchBack =
            new androidx.activity.OnBackPressedCallback(false) {
                @Override public void handleOnBackPressed() { closeSearch(); }
            };
    private DocumentSnapshot dishCursor, personCursor;
    private boolean usersMode, busy, failed, moreDishes;
    private String country = "";
    private DishFilter tags = DishFilter.NONE;
    private String searchText = "";
    private long revision = -1;
    private int generation;
    // Every dish of the chosen country. Null until the first roll after a reload.
    private List<FoodPostSummary> gachaDishes;
    private String lastGacha;
    private int gachaRequest;

    public HomeFragment() { super(R.layout.fragment_home); }

    public static HomeFragment search() { return new HomeFragment(); }

    private final androidx.activity.result.ActivityResultLauncher<android.content.Intent> countryPicker =
            CountryPickerActivity.register(this, code -> {
                if (binding == null) return;
                if (filter != null) showSheetCountry(code);
                else applyFilter(code, tags, order);
            });

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        binding = FragmentHomeBinding.bind(view);
        binding.translationBar.restore(state);
        history = new SearchHistory(requireContext(), FirebaseAuth.getInstance().getUid());
        String language = getResources().getConfiguration().getLocales().get(0).getLanguage();
        translations = new SearchTranslations(requireContext(), "en".equals(language) ? "en" : "ja", () -> {
            // Posts finish one by one. Redraw at most every 400 ms.
            view.removeCallbacks(applyTranslations);
            view.postDelayed(applyTranslations, 400);
        });
        PostAdapter.OnPostClickListener openPost = post -> {
            remember();
            Intent intent = new Intent(requireContext(), PostDetailActivity.class);
            intent.putExtra(PostDetailActivity.EXTRA_POST_ID, post.id);
            startActivity(intent);
        };
        UserRepository users = new UserRepository();
        dishes = new PostAdapter(binding.translationBar, users, openPost);
        dishes.setSearchLayout(true);
        people = new SearchUserAdapter(this::openProfile);
        binding.postList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.homeRefresh.setColorSchemeResources(R.color.foodlink_terracotta);
        binding.homeRefresh.setOnRefreshListener(this::reload);
        binding.more.setOnClickListener(v -> {
            if (busy) return;
            hideKeyboard();
            if (failed) reload();
            else if (usersMode) loadPeople();
            else loadPosts();
        });
        binding.login.setOnClickListener(v -> GuestGate.openLogin(requireActivity()));
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), searchBack);
        binding.searchBack.setOnClickListener(v -> closeSearch());
        binding.query.setOnClickListener(v -> openSearch());
        binding.clearQuery.setOnClickListener(v -> {
            binding.query.setText("");
            if (editing) focusQuery();
            else clearResults();
        });
        binding.submit.setOnClickListener(v -> {
            if (editing) submit();
            else openSearch();
        });
        binding.clearHistory.setOnClickListener(v -> {
            history.clear();
            updateSearchContent();
        });
        binding.query.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH && !(event != null
                    && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN)) {
                return false;
            }
            submit();
            return true;
        });
        binding.filterButton.setOnClickListener(v -> openFilter());
        binding.country.setOnClickListener(v -> openFilter());
        binding.time.setOnClickListener(v -> openFilter());
        binding.difficulty.setOnClickListener(v -> openFilter());
        binding.sortOrder.setOnClickListener(v -> openFilter());
        binding.country.setOnCloseIconClickListener(v -> applyFilter("", tags, order));
        binding.time.setOnCloseIconClickListener(v -> applyFilter(country, new DishFilter(0, tags.levels), order));
        binding.difficulty.setOnCloseIconClickListener(v ->
                applyFilter(country, new DishFilter(tags.minutes, java.util.Set.of()), order));
        binding.sortOrder.setOnCloseIconClickListener(v -> applyFilter(country, tags, DishOrder.NEWEST));
        if (state != null) {
            searchText = state.getString("query", "");
            country = state.getString("country", "");
            List<Integer> levels = state.getIntegerArrayList("levels");
            tags = new DishFilter(state.getInt("minutes"), levels == null ? java.util.Set.of() : new java.util.HashSet<>(levels));
            appliedQuery = state.getString("appliedQuery", "");
            usersMode = !appliedQuery.isEmpty() && state.getBoolean("users");
            editing = state.getBoolean("editing");
        }
        if (state != null) order = DishOrder.valueOf(state.getString("order", DishOrder.NEWEST.name()));
        binding.gachaButton.setOnClickListener(v -> rollGacha());
        renderSearchMode();
        if (usersMode) binding.mode.selectTab(binding.mode.getTabAt(1));
        binding.mode.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) { switchMode(tab.getPosition() == 1); }
            @Override public void onTabUnselected(TabLayout.Tab tab) { }
            @Override public void onTabReselected(TabLayout.Tab tab) { }
        });
        binding.query.setText(searchText);
        binding.query.setSelection(binding.query.length());
        binding.clearQuery.setVisibility(searchText.isEmpty() ? View.GONE : View.VISIBLE);
        binding.query.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable text) {
                binding.clearQuery.setVisibility(text.length() == 0 ? View.GONE : View.VISIBLE);
                searchText = text.toString();
                if (editing) updateSearchContent();
            }
        });
        switchMode(usersMode);
    }

    private void applyTranslations() {
        if (binding == null || searchText.isBlank()) return;
        if (editing) updateSearchContent();
        else showDishes();
    }

    private void switchMode(boolean users) {
        if (!usersMode && (failed || (busy && dishCursor == null))) revision = -1;
        cancelPending();
        usersMode = users;
        updateSearchContent();
        binding.postList.setAdapter(users ? people : dishes);
        if (users) {
            if (profilesLoaded) showPeople();
            else loadPeople();
        } else {
            if (revision != PostRepository.revision()) reload();
            else showDishes();
        }
    }

    private void cancelPending() {
        generation++;
        busy = failed = false;
        binding.homeRefresh.setRefreshing(false);
        binding.footer.setVisibility(View.GONE);
        binding.empty.setVisibility(View.GONE);
    }

    private void submit() {
        String term = searchText.trim();
        submit(term, SearchCriteria.isAccountQuery(term));
    }

    private void submit(String term, boolean users) {
        if (term.isBlank()) return;
        editing = false;
        appliedQuery = term;
        translations.retryFailed();
        if (!term.equals(searchText)) binding.query.setText(term);
        renderSearchMode();
        hideKeyboard();
        if (usersMode != users) binding.mode.selectTab(binding.mode.getTabAt(users ? 1 : 0));
        else {
            updateSearchContent();
            if (failed) reload();
            else if (users) showPeople();
            else showDishes();
        }
        remember();
        binding.postList.scrollToPosition(0);
    }

    private void openProfile(String uid) {
        for (DocumentSnapshot profile : profiles) {
            if (uid.equals(profile.getId())) {
                history.save(profileEntry(profile));
                break;
            }
        }
        hideKeyboard();
        Intent intent = new Intent(requireContext(), ProfileActivity.class);
        intent.putExtra(ProfileActivity.EXTRA_USER_ID, uid);
        startActivity(intent);
    }

    private void hideKeyboard() {
        InputMethodManager keyboard = requireContext().getSystemService(InputMethodManager.class);
        if (keyboard != null) keyboard.hideSoftInputFromWindow(binding.query.getWindowToken(), 0);
        binding.query.clearFocus();
    }

    private void remember() {
        String text = binding.query.getText().toString().trim();
        if (!usersMode || !SearchCriteria.userTerm(text).isEmpty()) history.save(new SearchHistory.Entry(text, "", "", usersMode));
    }

    private void openSearch() {
        editing = true;
        translations.retryFailed();
        renderSearchMode();
        updateSearchContent();
        focusQuery();
    }

    private void focusQuery() {
        binding.query.requestFocus();
        androidx.core.view.WindowCompat.getInsetsController(requireActivity().getWindow(), binding.query)
                .show(androidx.core.view.WindowInsetsCompat.Type.ime());
    }

    private void closeSearch() {
        hideKeyboard();
        if (!editing) {
            clearResults();
            return;
        }
        editing = false;
        binding.query.setText(appliedQuery);
        binding.query.setSelection(binding.query.length());
        renderSearchMode();
        updateSearchContent();
        if (!busy && !failed) {
            if (usersMode) showPeople();
            else showDishes();
        }
    }

    private void clearResults() {
        appliedQuery = "";
        binding.query.setText("");
        renderSearchMode();
        if (usersMode) binding.mode.selectTab(binding.mode.getTabAt(0));
        else {
            updateSearchContent();
            showDishes();
        }
        binding.postList.scrollToPosition(0);
    }

    private void renderSearchMode() {
        searchBack.setEnabled(editing || !appliedQuery.isEmpty());
        binding.searchInset.setVisibility(editing ? View.GONE : View.INVISIBLE);
        binding.searchBack.setVisibility(editing ? View.VISIBLE : View.GONE);
        binding.query.setFocusableInTouchMode(editing);
        binding.query.setFocusable(editing);
        ((MainActivity) requireActivity()).setBottomNavigationVisible(!editing);
    }

    private void updateSearchContent() {
        boolean input = editing;
        boolean results = !editing && !appliedQuery.isEmpty();
        binding.mode.setVisibility(results ? View.VISIBLE : View.GONE);
        binding.query.setHint(input ? R.string.explore_input_hint : R.string.explore_food_hint);
        binding.historyPanel.setVisibility(input ? View.VISIBLE : View.GONE);
        binding.results.setVisibility(input ? View.GONE : View.VISIBLE);
        binding.translationBar.setAvailable(!editing && !usersMode);
        binding.gacha.setVisibility(!editing && !results && !usersMode ? View.VISIBLE : View.GONE);
        showFilters();
        binding.resultCount.setVisibility(results && !busy && !failed ? View.VISIBLE : View.GONE);
        if (!input) return;
        translations.request(loaded);
        binding.entries.removeAllViews();
        binding.peopleEntries.removeAllViews();
        binding.peopleHeader.setVisibility(View.GONE);
        binding.historyPanel.scrollTo(0, 0);
        boolean recent = searchText.isBlank();
        binding.historyHeader.setVisibility(recent ? View.VISIBLE : View.GONE);
        binding.historyEmpty.setVisibility(View.GONE);
        if (recent) {
            addHistory();
            boolean empty = binding.entries.getChildCount() == 0;
            binding.historyEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
            binding.clearHistory.setVisibility(empty ? View.GONE : View.VISIBLE);
            return;
        }
        String term = searchText.trim();
        boolean id = SearchCriteria.isAccountQuery(term);
        addSuggestion(term, getString(R.string.search_for, term), id);
        if (!id) {
            for (String candidate : SearchCriteria.suggestions(term, tags.apply(loaded))) {
                addSuggestion(candidate, candidate, false);
            }
        }
        if (!profilesLoaded && !requestingProfiles && !usersMode) loadSuggestions();
        List<DocumentSnapshot> matches = matchingProfiles();
        if (!matches.isEmpty()) binding.peopleHeader.setVisibility(View.VISIBLE);
        for (int i = 0; i < Math.min(3, matches.size()); i++) {
            DocumentSnapshot profile = matches.get(i);
            addPerson(profileEntry(profile), profile, false);
        }
    }

    private SearchHistory.Entry profileEntry(DocumentSnapshot profile) {
        String name = profile.getString("displayName");
        String handle = profile.getString("accountId");
        return new SearchHistory.Entry(name == null || name.isBlank() ? getString(R.string.foodlink_member) : name,
                profile.getId(), handle == null ? "" : handle, true);
    }

    private void addPerson(SearchHistory.Entry entry, DocumentSnapshot profile, boolean recent) {
        ItemSearchHistoryBinding row = ItemSearchHistoryBinding.inflate(getLayoutInflater(),
                recent ? binding.entries : binding.peopleEntries, true);
        row.icon.setVisibility(View.GONE);
        row.avatar.setVisibility(View.VISIBLE);
        row.term.setText(entry.text);
        row.handle.setText("@" + entry.handle);
        row.handle.setVisibility(entry.handle.isEmpty() ? View.GONE : View.VISIBLE);
        String photo = profile == null ? null : profile.getString("photoUrl");
        Glide.with(row.avatar).load(StorageRepository.displayUrl(photo)).circleCrop()
                .placeholder(R.drawable.ic_nav_profile).error(R.drawable.ic_nav_profile).into(row.avatar);
        row.getRoot().setOnClickListener(v -> {
            if (recent) history.save(entry);
            openProfile(entry.uid);
        });
        if (recent) bindRemoval(row.action, entry);
        else row.action.setVisibility(View.INVISIBLE);
    }

    private void addSuggestion(String term, String label, boolean users) {
        ItemSearchHistoryBinding row = ItemSearchHistoryBinding.inflate(getLayoutInflater(), binding.entries, true);
        row.term.setText(label);
        row.icon.setImageResource(users ? R.drawable.ic_nav_profile : R.drawable.ic_nav_explore);
        row.getRoot().setOnClickListener(v -> submit(term, users));
        if (term.equals(searchText.trim())) row.action.setVisibility(View.INVISIBLE);
        else {
            row.action.setImageResource(R.drawable.ic_search_fill);
            row.action.setContentDescription(getString(R.string.search_fill, term));
            row.action.setOnClickListener(v -> {
                binding.query.setText(term);
                binding.query.setSelection(binding.query.length());
                focusQuery();
            });
        }
    }

    private void addHistory() {
        List<SearchHistory.Entry> saved = history.recent();
        for (SearchHistory.Entry entry : saved) {
            if (!entry.uid.isEmpty()) {
                DocumentSnapshot current = null;
                for (DocumentSnapshot profile : profiles) {
                    if (entry.uid.equals(profile.getId())) current = profile;
                }
                addPerson(current == null ? entry : profileEntry(current), current, true);
                if (!profilesLoaded && !requestingProfiles && !usersMode) loadSuggestions();
                continue;
            }
            ItemSearchHistoryBinding row = ItemSearchHistoryBinding.inflate(getLayoutInflater(), binding.entries, true);
            row.term.setText(entry.text);
            row.getRoot().setOnClickListener(v -> submit(entry.text, entry.users));
            bindRemoval(row.action, entry);
        }
    }

    private void bindRemoval(View button, SearchHistory.Entry entry) {
        button.setContentDescription(getString(R.string.explore_remove_history, entry.text));
        button.setOnClickListener(v -> {
            history.remove(entry);
            updateSearchContent();
        });
    }

    private Query publicProfiles() {
        return FirebaseFirestore.getInstance().collection("users")
                .whereEqualTo("publicProfile", true).limit(PAGE_SIZE);
    }

    private void loadSuggestions() {
        requestingProfiles = true;
        int request = ++profileRequest;
        publicProfiles().get().addOnCompleteListener(task -> {
            if (binding == null || request != profileRequest) return;
            requestingProfiles = false;
            if (!task.isSuccessful()) return;
            appendProfiles(task.getResult().getDocuments());
            if (editing) updateSearchContent();
        });
    }

    private void appendProfiles(List<DocumentSnapshot> page) {
        profiles.addAll(page);
        profilesLoaded = true;
        morePeople = page.size() == PAGE_SIZE;
        if (!page.isEmpty()) personCursor = page.get(page.size() - 1);
    }

    private List<DocumentSnapshot> matchingProfiles() {
        List<DocumentSnapshot> results = new ArrayList<>();
        for (DocumentSnapshot profile : profiles) {
            if (SearchCriteria.matchesUser(searchText, profile.getString("displayName"),
                    profile.getString("accountId"))) results.add(profile);
        }
        return results;
    }

    private String orderLabel() {
        return getString(switch (order) {
            case NEWEST -> R.string.sort_newest;
            case HIGHEST -> R.string.sort_highest;
            case MOST -> R.string.sort_most;
            case LIKED -> R.string.sort_liked;
        });
    }

    private String countryLabel(String code) {
        return code.isEmpty() ? getString(R.string.explore_all_countries)
                : CountryNames.name(code, getResources().getConfiguration().getLocales().get(0));
    }

    private String difficultyLabel() {
        List<String> names = new ArrayList<>();
        for (int level : tags.levels) names.add(getString(level == 1 ? R.string.difficulty_easy
                : level == 2 ? R.string.difficulty_medium : R.string.difficulty_hard));
        return String.join(getString(R.string.filter_separator), names);
    }

    // Choices in the sheet take effect together when the apply button is pressed.
    private void openFilter() {
        if (filterSheet != null) return;
        hideKeyboard();
        filter = SheetFilterBinding.inflate(getLayoutInflater());
        filterSheet = new com.google.android.material.bottomsheet.BottomSheetDialog(requireContext());
        filter.sheetCountry.setOnClickListener(v -> countryPicker.launch(CountryPickerActivity.intent(
                requireContext(), CountryPickerActivity.Mode.FILTER, sheetCountry)));
        filter.reset.setOnClickListener(v -> showSheetChoices("", DishFilter.NONE, DishOrder.NEWEST));
        filter.apply.setOnClickListener(v -> {
            int id = filter.options.getCheckedRadioButtonId();
            DishOrder next = id == R.id.highest ? DishOrder.HIGHEST : id == R.id.most ? DishOrder.MOST
                    : id == R.id.liked ? DishOrder.LIKED : DishOrder.NEWEST;
            int time = filter.times.getCheckedChipId();
            int minutes = time == R.id.within_15 ? 15 : time == R.id.within_30 ? 30 : time == R.id.within_45 ? 45 : 0;
            java.util.Set<Integer> levels = new java.util.HashSet<>();
            if (filter.easy.isChecked()) levels.add(1);
            if (filter.medium.isChecked()) levels.add(2);
            if (filter.hard.isChecked()) levels.add(3);
            filterSheet.dismiss();
            applyFilter(sheetCountry, new DishFilter(minutes, levels), next);
        });
        filter.within15.setText(getString(R.string.time_within, 15));
        filter.within30.setText(getString(R.string.time_within, 30));
        filter.within45.setText(getString(R.string.time_within, 45));
        showSheetChoices(country, tags, order);
        filterSheet.setContentView(filter.getRoot());
        View sheet = (View) filter.getRoot().getParent();
        sheet.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                requireContext().getColor(R.color.foodlink_surface)));
        // Elevation would mix the primary colour into the background.
        filterSheet.setOnShowListener(d -> {
            if (sheet.getBackground() instanceof com.google.android.material.shape.MaterialShapeDrawable shape) shape.setElevation(0);
        });
        filterSheet.getBehavior().setSkipCollapsed(true);
        filterSheet.getBehavior().setState(com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED);
        filterSheet.setOnDismissListener(d -> {
            filterSheet = null;
            filter = null;
        });
        filterSheet.show();
    }

    private void showSheetChoices(String code, DishFilter chosen, DishOrder choice) {
        showSheetCountry(code);
        filter.within15.setChecked(chosen.minutes == 15);
        filter.within30.setChecked(chosen.minutes == 30);
        filter.within45.setChecked(chosen.minutes == 45);
        filter.easy.setChecked(chosen.levels.contains(1));
        filter.medium.setChecked(chosen.levels.contains(2));
        filter.hard.setChecked(chosen.levels.contains(3));
        filter.options.check(switch (choice) {
            case NEWEST -> R.id.newest;
            case HIGHEST -> R.id.highest;
            case MOST -> R.id.most;
            case LIKED -> R.id.liked;
        });
    }

    private void showSheetCountry(String code) {
        sheetCountry = code;
        filter.sheetCountry.setText(countryLabel(code));
    }

    private void applyFilter(String nextCountry, DishFilter nextTags, DishOrder nextOrder) {
        boolean countryChanged = !country.equals(nextCountry);
        if (!countryChanged && tags.equals(nextTags) && order == nextOrder) return;
        country = nextCountry;
        tags = nextTags;
        order = nextOrder;
        showFilters();
        if (countryChanged || failed || dishCursor == null && busy) reload();
        else {
            cancelPending();
            showDishes();
        }
        binding.postList.scrollToPosition(0);
    }

    /** Shows only the choices that differ from the default, each with a button to remove it. */
    private void showFilters() {
        boolean active = !country.isEmpty() || !tags.isEmpty() || order != DishOrder.NEWEST;
        boolean dishesShown = !editing && !usersMode;
        binding.filterButton.setVisibility(dishesShown ? View.VISIBLE : View.GONE);
        binding.searchEnd.setVisibility(dishesShown ? View.GONE : View.VISIBLE);
        binding.filterButton.setImageTintList(android.content.res.ColorStateList.valueOf(
                requireContext().getColor(active ? R.color.foodlink_terracotta : R.color.foodlink_charcoal)));
        binding.filters.setVisibility(dishesShown && active ? View.VISIBLE : View.GONE);
        binding.country.setVisibility(country.isEmpty() ? View.GONE : View.VISIBLE);
        binding.country.setText(countryLabel(country));
        binding.country.setCloseIconContentDescription(getString(R.string.filter_remove, countryLabel(country)));
        String time = getString(R.string.time_within, tags.minutes);
        binding.time.setVisibility(tags.minutes == 0 ? View.GONE : View.VISIBLE);
        binding.time.setText(time);
        binding.time.setCloseIconContentDescription(getString(R.string.filter_remove, time));
        binding.difficulty.setVisibility(tags.levels.isEmpty() ? View.GONE : View.VISIBLE);
        binding.difficulty.setText(difficultyLabel());
        binding.difficulty.setCloseIconContentDescription(getString(R.string.filter_remove, difficultyLabel()));
        binding.sortOrder.setVisibility(order == DishOrder.NEWEST ? View.GONE : View.VISIBLE);
        binding.sortOrder.setText(orderLabel());
        binding.sortOrder.setCloseIconContentDescription(getString(R.string.filter_remove, orderLabel()));
    }

    @Override public void onResume() {
        super.onResume();
        binding.translationBar.refreshSetting();
        if (binding.gachaProgress.getVisibility() != View.VISIBLE) binding.gachaButton.setEnabled(true);
        dishes.refreshFavorites();
        if (!usersMode && revision != PostRepository.revision()) reload();
    }

    private void reload() {
        cancelPending();
        if (usersMode) {
            people.clear();
            personCursor = null;
            profiles.clear();
            profilesLoaded = morePeople = false;
            loadPeople();
            return;
        }
        gachaDishes = null;
        stopGacha();
        loaded.clear();
        translations.reset();
        scores.clear();
        dishes.resetRatings();
        dishes.replaceAll(List.of());
        moreDishes = false;
        dishCursor = null;
        loadPosts();
    }

    private int loading() {
        busy = true;
        binding.resultCount.setVisibility(View.GONE);
        failed = false;
        binding.empty.setVisibility(View.GONE);
        binding.postList.setVisibility(View.VISIBLE);
        binding.footer.setVisibility(View.GONE);
        binding.homeRefresh.setRefreshing(true);
        return ++generation;
    }

    private boolean completed(int request) {
        if (request != generation || binding == null) return false;
        busy = false;
        binding.homeRefresh.setRefreshing(false);
        return true;
    }

    private void loadPosts() {
        revision = PostRepository.revision();
        int request = loading();
        posts.loadPublishedPage(country, dishCursor, new PostRepository.PageCallback() {
            @Override public void onSuccess(List<FoodPostSummary> page, DocumentSnapshot last, boolean more) {
                if (!completed(request)) return;
                loaded.addAll(page);
                dishCursor = last;
                moreDishes = more;
                if (editing) updateSearchContent();
                showDishes();
            }
            @Override public void onFailure() { error(request); }
        });
    }

    private void rollGacha() {
        binding.gachaButton.setEnabled(false);
        if (gachaDishes != null) {
            openGacha();
            return;
        }
        binding.gachaButton.setVisibility(View.INVISIBLE);
        binding.gachaProgress.setVisibility(View.VISIBLE);
        // Continue from the pages that the list already has.
        List<FoodPostSummary> all = new ArrayList<>(loaded);
        if (dishCursor != null && !moreDishes) finishGacha(all);
        else loadGacha(all, dishCursor, ++gachaRequest);
    }

    private void loadGacha(List<FoodPostSummary> all, DocumentSnapshot after, int request) {
        posts.loadPublishedPage(country, after, new PostRepository.PageCallback() {
            @Override public void onSuccess(List<FoodPostSummary> page, DocumentSnapshot last, boolean more) {
                if (binding == null || request != gachaRequest) return;
                all.addAll(page);
                if (more) loadGacha(all, last, request);
                else finishGacha(all);
            }
            @Override public void onFailure() {
                if (binding == null || request != gachaRequest) return;
                stopGacha();
                Toast.makeText(requireContext(), R.string.gacha_failed, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void finishGacha(List<FoodPostSummary> all) {
        stopGacha();
        gachaDishes = all;
        // The user may have started a search or left the screen while the dishes were loading.
        if (isResumed() && binding.gacha.getVisibility() == View.VISIBLE) openGacha();
    }

    private void openGacha() {
        FoodPostSummary dish = DishGacha.pick(tags.apply(gachaDishes), lastGacha, new java.util.Random());
        if (dish == null) {
            binding.gachaButton.setEnabled(true);
            Toast.makeText(requireContext(), tags.isEmpty() ? R.string.gacha_empty : R.string.gacha_no_match, Toast.LENGTH_LONG).show();
            return;
        }
        lastGacha = dish.id;
        // Stays disabled until this screen is shown again, so a double tap opens one dish.
        binding.gachaButton.setEnabled(false);
        startActivity(new Intent(requireContext(), PostDetailActivity.class)
                .putExtra(PostDetailActivity.EXTRA_POST_ID, dish.id));
    }

    private void stopGacha() {
        gachaRequest++;
        binding.gachaProgress.setVisibility(View.GONE);
        binding.gachaButton.setVisibility(View.VISIBLE);
        binding.gachaButton.setEnabled(true);
    }

    private void loadPeople() {
        int request = loading();
        profileRequest++;
        requestingProfiles = false;
        Query query = publicProfiles();
        if (personCursor != null) query = query.startAfter(personCursor);
        query.get().addOnCompleteListener(task -> {
            if (!task.isSuccessful()) { error(request); return; }
            if (!completed(request)) return;
            List<DocumentSnapshot> page = task.getResult().getDocuments();
            appendProfiles(page);
            if (editing) updateSearchContent();
            showPeople();
        });
    }

    private void showPeople() {
        if (binding == null || editing || !usersMode || busy || failed || !profilesLoaded) return;
        binding.postList.setVisibility(View.VISIBLE);
        List<DocumentSnapshot> results = matchingProfiles();
        showCount(results.size(), morePeople);
        people.clear();
        people.append(results);
        if (results.isEmpty()) {
            empty(morePeople ? R.string.explore_no_matches : R.string.explore_user_empty, false);
        } else binding.empty.setVisibility(View.GONE);
        footer(morePeople, !SearchCriteria.userTerm(searchText).isEmpty());
    }

    private void error(int request) {
        if (!completed(request)) return;
        failed = true;
        binding.postList.setVisibility(View.INVISIBLE);
        boolean guest = FirebaseAuth.getInstance().getCurrentUser() == null;
        int error = usersMode ? R.string.explore_user_search_failed : R.string.search_load_failed;
        empty(guest ? R.string.explore_guest_error : error, guest);
        binding.more.setText(R.string.retry);
        binding.scope.setVisibility(View.GONE);
        binding.footer.setVisibility(View.VISIBLE);
    }

    // Bound concurrent queries while reading every matching recipe before ranking.
    private void collectRatings(List<FoodPostSummary> results, int start, int request) {
        if (binding == null || request != generation) return;
        int end = Math.min(start + 6, results.size());
        List<com.google.android.gms.tasks.Task<DishOrder.Rating>> batch = new ArrayList<>();
        for (int i = start; i < end; i++) {
            FoodPostSummary dish = results.get(i);
            batch.add(dishes.dishRatings.get(dish.id, dish.authorId));
        }
        com.google.android.gms.tasks.Tasks.whenAll(batch).addOnCompleteListener(done -> {
            if (binding == null || request != generation) return;
            if (!done.isSuccessful()) { error(request); return; }
            for (int i = start; i < end; i++) scores.put(results.get(i).id, batch.get(i - start).getResult());
            if (end < results.size()) collectRatings(results, end, request);
            else if (completed(request)) showDishes();
        });
    }

    private void showDishes() {
        if (binding == null || editing || busy || failed || usersMode) return;
        binding.postList.setVisibility(View.VISIBLE);
        boolean filtered = !searchText.trim().isEmpty();
        if (filtered) translations.request(loaded);
        SearchCriteria criteria = new SearchCriteria(searchText, true);
        List<FoodPostSummary> results = new ArrayList<>();
        for (FoodPostSummary post : tags.apply(loaded)) if (criteria.matches(post)) results.add(post);
        // Filtering and sorting happen here, so they need every dish and not just the first pages.
        if (moreDishes && (order != DishOrder.NEWEST || !tags.isEmpty())) {
            loadPosts();
            return;
        }
        if (order != DishOrder.NEWEST) {
            List<FoodPostSummary> missing = new ArrayList<>();
            for (FoodPostSummary post : results) {
                post.likeCount = LikeRepository.count(post.id, post.likeCount);
                if (order.needsRatings() && !scores.containsKey(post.id)) missing.add(post);
            }
            if (!missing.isEmpty()) {
                collectRatings(missing, 0, loading());
                return;
            }
            order.sort(results, scores);
        }
        showCount(results.size(), moreDishes);
        dishes.replaceAll(results);
        if (results.isEmpty()) {
            empty(moreDishes ? R.string.explore_no_matches : R.string.discover_no_results, false);
        } else binding.empty.setVisibility(View.GONE);
        footer(moreDishes, filtered && !results.isEmpty());
    }

    private void showCount(int count, boolean more) {
        binding.resultCount.setVisibility(!editing && !appliedQuery.isEmpty() ? View.VISIBLE : View.GONE);
        String text = getString(more ? R.string.search_partial : R.string.search_count, count);
        var status = usersMode ? SearchTranslations.Status.READY : translations.status();
        if (status == SearchTranslations.Status.TRANSLATING) text += "\n" + getString(R.string.search_translating);
        if (status == SearchTranslations.Status.UNAVAILABLE) text += "\n" + getString(R.string.search_untranslated);
        binding.resultCount.setText(text);
    }

    private void empty(int message, boolean showLogin) {
        binding.status.setText(message == R.string.explore_no_matches ? getString(message, usersMode ? profiles.size() : loaded.size()) : getString(message));
        binding.login.setVisibility(showLogin ? View.VISIBLE : View.GONE);
        binding.empty.setVisibility(View.VISIBLE);
    }

    private void footer(boolean more, boolean filtered) {
        binding.scope.setVisibility(filtered ? View.VISIBLE : View.GONE);
        if (filtered) binding.scope.setText(getString(R.string.explore_search_scope, usersMode ? profiles.size() : loaded.size()));
        binding.more.setText(filtered ? R.string.explore_next_search : R.string.explore_next);
        binding.footer.setVisibility(more ? View.VISIBLE : View.GONE);
    }

    @Override public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        if (binding != null) binding.translationBar.save(out);
        out.putString("appliedQuery", appliedQuery);
        out.putString("order", order.name());
        out.putBoolean("editing", editing);
        out.putString("query", searchText);
        out.putString("country", country);
        out.putInt("minutes", tags.minutes);
        out.putIntegerArrayList("levels", new ArrayList<>(tags.levels));
        out.putBoolean("users", usersMode);
    }

    @Override public void onDestroyView() {
        if (filterSheet != null) filterSheet.dismiss();
        if (editing) ((MainActivity) requireActivity()).setBottomNavigationVisible(true);
        cancelPending();
        profileRequest++;
        gachaRequest++;
        gachaDishes = null;
        requestingProfiles = false;
        translations.close();
        binding.getRoot().removeCallbacks(applyTranslations);
        binding.postList.setAdapter(null);
        binding = null;
        revision = -1;
        super.onDestroyView();
    }
}
