package jp.ac.meijou.android.a20260903teamwork;

import android.os.Bundle;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import jp.ac.meijou.android.a20260903teamwork.data.AccountDeletion;
import jp.ac.meijou.android.a20260903teamwork.databinding.ActivityDeleteAccountBinding;

public final class DeleteAccountActivity extends AppCompatActivity {
    private enum State { READY, CHECKING, REMOVING, INVALID, INTERRUPTED, DONE }

    public static final class DeletionModel extends ViewModel {
        final MutableLiveData<State> state = new MutableLiveData<>(State.READY);
        final String uid = FirebaseAuth.getInstance().getUid();

        void start(String password) {
            var user = FirebaseAuth.getInstance().getCurrentUser();
            if (user == null || !user.getUid().equals(uid) || user.getEmail() == null) {
                state.setValue(State.INVALID);
                return;
            }
            state.setValue(State.CHECKING);
            user.reauthenticate(EmailAuthProvider.getCredential(user.getEmail(), password))
                    .addOnCompleteListener(checked -> {
                        if (!checked.isSuccessful()) { state.setValue(State.INVALID); return; }
                        state.setValue(State.REMOVING);
                        new AccountDeletion(user).run().addOnCompleteListener(result ->
                                state.setValue(result.isSuccessful() ? State.DONE : State.INTERRUPTED));
                    });
        }
    }

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        var model = new ViewModelProvider(this).get(DeletionModel.class);
        var binding = ActivityDeleteAccountBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(this);
        var user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) binding.accountEmail.setText(user.getEmail());
        var lock = new OnBackPressedCallback(false) {
            @Override public void handleOnBackPressed() { /* Wait for deletion to finish. */ }
        };
        getOnBackPressedDispatcher().addCallback(this, lock);
        binding.cancel.setOnClickListener(v -> finish());
        binding.back.setOnClickListener(v -> finish());
        binding.confirm.setOnClickListener(v -> {
            if (binding.password.length() == 0) {
                binding.password.setError(getString(R.string.msg_need_password));
                return;
            }
            new MaterialAlertDialogBuilder(this)
                    .setTitle(getString(R.string.msg_confirm_delete))
                    .setMessage(getString(R.string.msg_irreversible))
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.delete, (dialog, which) -> {
                        model.start(binding.password.getText().toString());
                        binding.password.setText("");
                    }).show();
        });
        model.state.observe(this, state -> {
            boolean busy = state == State.CHECKING || state == State.REMOVING;
            lock.setEnabled(busy);
            binding.cancel.setEnabled(!busy);
            binding.back.setEnabled(!busy);
            binding.confirm.setEnabled(!busy);
            binding.password.setEnabled(!busy);
            if (state == State.DONE) {
                SearchHistory.clearAll(this, model.uid);
                Toast.makeText(this, getString(R.string.msg_deleted), Toast.LENGTH_SHORT).show();
                AuthFlowRouter.openAndClear(this, MainActivity.class);
                return;
            }
            binding.status.setText(switch (state) {
                case CHECKING -> getString(R.string.msg_checking);
                case REMOVING -> getString(R.string.msg_removing);
                case INVALID -> getString(R.string.msg_invalid_password);
                case INTERRUPTED -> getString(R.string.msg_interrupted);
                default -> "";
            });
        });
    }
}
