package jp.ac.meijou.android.a20260903teamwork;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeMap;

import jp.ac.meijou.android.a20260903teamwork.data.BlockRepository;
import jp.ac.meijou.android.a20260903teamwork.data.PostRepository;
import jp.ac.meijou.android.a20260903teamwork.data.UserRepository;
import jp.ac.meijou.android.a20260903teamwork.databinding.FragmentHomeBinding;
import jp.ac.meijou.android.a20260903teamwork.model.FoodPostSummary;
import jp.ac.meijou.android.a20260903teamwork.util.CountryNames;

public class HomeFragment extends Fragment {
    private final PostRepository posts = new PostRepository();
    private final List<FoodPostSummary> loaded = new ArrayList<>();
    private final List<String> countries = new ArrayList<>();
    private FragmentHomeBinding binding;
    private PostAdapter adapter;
    private Set<String> blocked;
    private DocumentSnapshot cursor;
    private boolean searching;
    private boolean hasMore;
    private boolean busy;
    private boolean failed;
    private int generation;

    public HomeFragment() {
        super(R.layout.fragment_home);
    }

    public static HomeFragment search() {
        HomeFragment fragment = new HomeFragment();
        Bundle args = new Bundle();
        args.putBoolean("search", true);
        fragment.setArguments(args);
        return fragment;
    }

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        binding = FragmentHomeBinding.bind(view);
        searching = getArguments() != null && getArguments().getBoolean("search");
        adapter = new PostAdapter(new UserRepository(), post -> {
            Intent intent = new Intent(requireContext(), PostDetailActivity.class);
            intent.putExtra(PostDetailActivity.EXTRA_POST_ID, post.id);
            startActivity(intent);
        });
        binding.postList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.postList.setAdapter(adapter);
        binding.homeRefresh.setOnRefreshListener(this::reload);
        binding.more.setOnClickListener(button -> {
            if (failed) reload();
            else fetchPage(generation);
        });
        if (searching) prepareSearch();
    }

    private void prepareSearch() {
        binding.title.setText(R.string.nav_explore);
        binding.query.setVisibility(View.VISIBLE);
        binding.country.setVisibility(View.VISIBLE);
        TreeMap<String, String> choices = new TreeMap<>(java.text.Collator.getInstance(Locale.JAPAN));
        for (String code : Locale.getISOCountries()) choices.put(CountryNames.name(code), code);
        countries.clear();
        countries.add("");
        countries.addAll(choices.values());
        List<String> names = new ArrayList<>(choices.keySet());
        names.add(0, "すべての国・地域");
        binding.country.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, names));
        binding.country.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View row, int index, long id) { display(); }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
        binding.query.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence text, int start, int before, int count) { display(); }
            @Override public void afterTextChanged(Editable text) { }
        });
    }

    @Override public void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        int request = ++generation;
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            AuthFlowRouter.openAndClear(requireActivity(), WelcomeActivity.class);
            return;
        }
        busy = true;
        failed = false;
        cursor = null;
        loaded.clear();
        binding.homeRefresh.setRefreshing(true);
        binding.more.setVisibility(View.GONE);
        binding.status.setVisibility(View.GONE);
        new BlockRepository().load(uid, new BlockRepository.BlocksCallback() {
            @Override public void onSuccess(Set<String> ids) {
                if (request != generation) return;
                blocked = ids;
                fetchPage(request);
            }
            @Override public void onFailure() { error(request); }
        });
    }

    private void fetchPage(int request) {
        busy = true;
        binding.more.setVisibility(View.GONE);
        binding.homeRefresh.setRefreshing(true);
        posts.loadPublishedPage(cursor, new PostRepository.PageCallback() {
            @Override public void onSuccess(List<FoodPostSummary> page, DocumentSnapshot last, boolean more) {
                if (request != generation) return;
                for (FoodPostSummary post : page) {
                    if (!blocked.contains(post.authorId)) loaded.add(post);
                }
                cursor = last;
                hasMore = more;
                if (more && (searching || loaded.isEmpty())) {
                    fetchPage(request);
                    return;
                }
                busy = false;
                binding.homeRefresh.setRefreshing(false);
                display();
            }
            @Override public void onFailure() { error(request); }
        });
    }

    private void error(int request) {
        if (request != generation) return;
        busy = false;
        failed = true;
        binding.homeRefresh.setRefreshing(false);
        adapter.replaceAll(new ArrayList<>());
        binding.status.setText(R.string.home_error_title);
        binding.status.setVisibility(View.VISIBLE);
        binding.more.setText(R.string.retry);
        binding.more.setVisibility(View.VISIBLE);
    }

    private void display() {
        if (binding == null || busy || failed) return;
        List<FoodPostSummary> results = new ArrayList<>();
        String query = normalize(binding.query.getText().toString().trim());
        String country = searching ? countries.get(Math.max(0, binding.country.getSelectedItemPosition())) : "";
        for (FoodPostSummary post : loaded) {
            if (!country.isEmpty() && !post.countryCodes.contains(country)) continue;
            String text = post.title + " " + post.story + " " + android.text.TextUtils.join(" ", post.ingredientNames);
            if (normalize(text).contains(query)) results.add(post);
        }
        adapter.replaceAll(results);
        binding.status.setText(searching ? R.string.discover_no_results : R.string.home_empty_title);
        binding.status.setVisibility(results.isEmpty() ? View.VISIBLE : View.GONE);
        binding.more.setText("続きを読み込む");
        binding.more.setVisibility(hasMore ? View.VISIBLE : View.GONE);
    }

    private String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
    }

    @Override public void onDestroyView() {
        generation++;
        binding.postList.setAdapter(null);
        binding = null;
        super.onDestroyView();
    }
}
