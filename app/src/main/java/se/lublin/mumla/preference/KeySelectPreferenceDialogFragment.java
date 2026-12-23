package se.lublin.mumla.preference;

import static java.util.Objects.requireNonNull;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.View.OnKeyListener;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.preference.PreferenceDialogFragmentCompat;

import se.lublin.mumla.R;
import se.lublin.mumla.Settings;
import se.lublin.mumla.service.BluetoothPttMic;

public class KeySelectPreferenceDialogFragment extends PreferenceDialogFragmentCompat implements OnKeyListener {
    /** IW2DPO 21-12-2026-1: the key name is shown for this time, then saved automatically. */
    private static final long AUTO_SAVE_DELAY_MS = 2000;

    private TextView mValueView;
    private int mCurrentValue;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    /** True after the first key: the following keys are ignored until the dialog closes. */
    private boolean mKeyCaptured;
    private final Runnable mAutoSave = () -> {
        saveCurrentValue();
        // The dialog may be in background (e.g. Hytalk opened by the PTT on the P50)
        dismissAllowingStateLoss();
    };

    public static KeySelectPreferenceDialogFragment newInstance(String key) {
        final KeySelectPreferenceDialogFragment fragment = new KeySelectPreferenceDialogFragment();
        final Bundle b = new Bundle(1);
        b.putString(ARG_KEY, key);
        fragment.setArguments(b);
        return fragment;
    }

    @Override
    protected void onPrepareDialogBuilder(@NonNull AlertDialog.Builder builder) {
        super.onPrepareDialogBuilder(builder);

        // IW2DPO 21-12-2026-1: no OK button, the pressed key is saved automatically.
        // (On radios without touch screen the arrows used to reach OK replaced the key.)
        builder.setPositiveButton(null, null);

        builder.setNeutralButton(R.string.reset_key, (dialog, which) -> {
            mHandler.removeCallbacks(mAutoSave);
            mCurrentValue = 0;
            // A NeutralButton causes onDialogClosed to be called with positiveResult==false,
            // so we persist manually here.
            saveCurrentValue();
        });
    }

    @Override
    protected void onBindDialogView(@NonNull View view) {
        super.onBindDialogView(view);

        view.setOnKeyListener(this);
        view.setFocusableInTouchMode(true);
        view.requestFocus();

        mValueView = view.findViewById(R.id.key_select_value_view);
        KeySelectDialogPreference preference = (KeySelectDialogPreference) getPreference();
        // IW2DPO: testo istruzioni specifico (PTT / Vol-up / Vol-down) se definito
        // con android:dialogMessage nell'XML delle impostazioni.
        TextView messageView = view.findViewById(R.id.key_select_message_view);
        CharSequence message = preference.getDialogMessage();
        if (messageView != null && message != null && message.length() > 0) {
            messageView.setText(message);
        }
        // IW2DPO 23-12-2026-1: Hytera P50 Pro only, show the default PTT key (F2)
        final int defaultKey = Settings.PREF_PUSH_KEY.equals(preference.getKey())
                && Settings.isHyteraP50Pro() ? Settings.DEFAULT_PUSH_KEY_P50_PRO : 0;
        mCurrentValue = requireNonNull(preference.getSharedPreferences())
                .getInt(preference.getKey(), defaultKey);
        updateValueView();

        // IW2DPO 19-11-2026-2: keys of a Bluetooth speaker-microphone (AVRCP media keys)
        // do not reach this dialog as normal key events: capture them from the media session.
        BluetoothPttMic.setKeyCaptureListener(keyCode -> {
            if (mValueView != null && keyCode != KeyEvent.KEYCODE_BACK) {
                captureKey(keyCode);
            }
        });
    }

    @Override
    public void onDestroyView() {
        mHandler.removeCallbacks(mAutoSave); // IW2DPO 21-12-2026-1
        BluetoothPttMic.setKeyCaptureListener(null); // IW2DPO 19-11-2026-2
        super.onDestroyView();
    }


    @Override
    public boolean onKey(View v, int keyCode, KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN) {
            return false;
        }
        if (keyCode != KeyEvent.KEYCODE_BACK) {
            // Ignore the repeats of a key already held down when the dialog was opened
            if (event.getRepeatCount() == 0) {
                captureKey(keyCode);
            }
        } else {
            dismiss(); // Back: close without saving
        }
        return true;
    }

    /**
     * IW2DPO 21-12-2026-1: takes the first key pressed, shows its name for 2 seconds,
     * then saves it and closes the dialog.
     */
    private void captureKey(int keyCode) {
        if (mKeyCaptured || keyCode == KeyEvent.KEYCODE_UNKNOWN) {
            return;
        }
        mKeyCaptured = true;
        mCurrentValue = keyCode;
        updateValueView();
        mHandler.postDelayed(mAutoSave, AUTO_SAVE_DELAY_MS);
    }

    private void saveCurrentValue() {
        KeySelectDialogPreference preference = (KeySelectDialogPreference) getPreference();
        if (preference.callChangeListener(mCurrentValue)) {
            requireNonNull(preference.getSharedPreferences())
                    .edit().putInt(preference.getKey(), mCurrentValue).apply();
        }
    }

    private void updateValueView() {
        if (mCurrentValue == 0) {
            mValueView.setText(R.string.no_ptt_key_iw2dpo); // IW2DPO 07-12-2026-3: was no_ptt_key ("Nessuna chiave")
        } else {
            final String stripPrefix = "KEYCODE_";
            String keyName = KeyEvent.keyCodeToString(mCurrentValue);
            if (keyName.startsWith(stripPrefix)) {
                keyName = keyName.substring(stripPrefix.length());
            }
            mValueView.setText(keyName);
        }
    }

    @Override
    public void onDialogClosed(boolean positiveResult) {
        // Nothing to save here: see mAutoSave and the "Reset key" button
        mHandler.removeCallbacks(mAutoSave);
        BluetoothPttMic.setKeyCaptureListener(null); // IW2DPO 19-11-2026-2
    }
}
