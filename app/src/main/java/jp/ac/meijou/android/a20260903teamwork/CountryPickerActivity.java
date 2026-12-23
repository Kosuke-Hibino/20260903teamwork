package jp.ac.meijou.android.a20260903teamwork;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import androidx.activity.result.ActivityResultCaller;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.text.Collator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import jp.ac.meijou.android.a20260903teamwork.databinding.ActivityCountryPickerBinding;
import jp.ac.meijou.android.a20260903teamwork.databinding.ItemCountryBinding;
import jp.ac.meijou.android.a20260903teamwork.util.CountryNames;

public final class CountryPickerActivity extends AppCompatActivity {
    private static final String CODE = "country_code";
    private static final String MODE = "picker_mode";
    enum Mode { FILTER, DISH, RESIDENCE }

    private ActivityCountryPickerBinding binding;
    private String selected;
    private Mode mode;
    private final List<Country> all = new ArrayList<>();
    private final List<Country> visible = new ArrayList<>();
    private final Rows rows = new Rows();

    static ActivityResultLauncher<Intent> register(ActivityResultCaller host, Consumer<String> callback) {
        return host.registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            Intent data = result.getData();
            if (result.getResultCode() == RESULT_OK && data != null && data.hasExtra(CODE)) {
                callback.accept(data.getStringExtra(CODE));
            }
        });
    }

    static Intent intent(android.content.Context context, Mode mode, String code) {
        return new Intent(context, CountryPickerActivity.class).putExtra(MODE, mode.name()).putExtra(CODE, code);
    }

    static void display(TextView field, String code) {
        field.setText(valid(code) ? flag(code) + "  " + CountryNames.name(code, field.getResources().getConfiguration().getLocales().get(0)) : "");
    }

    static boolean valid(String code) {
        return code != null && java.util.Arrays.asList(Locale.getISOCountries()).contains(code);
    }

    private static String flag(String code) {
        return new String(Character.toChars(0x1F1E6 + code.charAt(0) - 'A'))
                + new String(Character.toChars(0x1F1E6 + code.charAt(1) - 'A'));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = ActivityCountryPickerBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(this);
        mode = Mode.valueOf(getIntent().getStringExtra(MODE));
        selected = getIntent().getStringExtra(CODE);
        if (!valid(selected)) selected = "";
        binding.heading.setText(switch (mode) {
            case RESIDENCE -> R.string.residence_country;
            case DISH -> R.string.country_dish;
            case FILTER -> R.string.country_choose;
        });
        binding.back.setOnClickListener(v -> finish());
        if (mode == Mode.DISH && !selected.isEmpty()) {
            binding.reset.setVisibility(View.VISIBLE);
            binding.reset.setOnClickListener(v -> choose(""));
        }

        for (String code : Locale.getISOCountries()) all.add(new Country(code));
        Collator order = Collator.getInstance(getResources().getConfiguration().getLocales().get(0));
        all.sort((a,b) -> order.compare(a.name, b.name));
        binding.countries.setAdapter(rows);
        binding.countries.setOnItemClickListener((parent, view, position, id) -> choose(visible.get(position).code));
        binding.clear.setOnClickListener(v -> binding.query.setText(""));
        binding.query.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable text) { filter(text.toString()); }
        });
        filter("");
    }

    private void choose(String code) {
        setResult(RESULT_OK, new Intent().putExtra(CODE, code));
        finish();
    }

    static String normalize(String text) {
        String value = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFKC)
                .trim().toLowerCase(Locale.ROOT);
        StringBuilder key = new StringBuilder();
        for (char c : value.toCharArray()) {
            if (c >= 'ぁ' && c <= 'ゖ') c += 0x60;
            key.append(c);
        }
        return key.toString();
    }

    private void filter(String text) {
        String query = normalize(text);
        visible.clear();
        for (Country item : all) {
            boolean exact = item.code.equalsIgnoreCase(query);
            if (!exact && !item.key.contains(query)) continue;
            if (exact || (query.isEmpty() && selected.equals(item.code))) visible.add(0, item);
            else visible.add(item);
        }
        if (mode == Mode.FILTER && query.isEmpty()) visible.add(0, new Country(""));
        rows.notifyDataSetChanged();
        binding.countries.setSelection(0);
        binding.clear.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);
        binding.empty.setVisibility(visible.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private class Country {
        final String code, name, english, key;
        Country(String code) {
            this.code = code;
            name = CountryNames.name(code, getResources().getConfiguration().getLocales().get(0));
            english = new Locale("", code).getDisplayCountry(Locale.ENGLISH);
            key = normalize(CountryNames.name(code) + " " + english + " " + code);
        }
    }

    private class Rows extends BaseAdapter {
        @Override public int getCount() { return visible.size(); }
        @Override public Country getItem(int position) { return visible.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override public View getView(int position, View recycled, ViewGroup parent) {
            ItemCountryBinding row = recycled == null
                    ? ItemCountryBinding.inflate(getLayoutInflater(), parent, false) : ItemCountryBinding.bind(recycled);
            Country item = getItem(position);
            boolean any = item.code.isEmpty();
            boolean active = selected.equals(item.code);
            row.flag.setText(any ? "🌐" : flag(item.code));
            row.name.setText(any ? getString(R.string.explore_all_countries) : item.name);
            row.subtitle.setVisibility(any ? View.GONE : View.VISIBLE);
            row.subtitle.setText((item.name.equals(item.english) ? CountryNames.name(item.code) : item.english) + "  ·  " + item.code);
            row.check.setVisibility(active ? View.VISIBLE : View.INVISIBLE);
            row.name.setTextColor(getColor(active ? R.color.foodlink_terracotta_dark : R.color.foodlink_charcoal));
            row.getRoot().setBackgroundColor(active ? getColor(R.color.foodlink_indigo_soft) : 0);
            return row.getRoot();
        }
    }
}
