/*
 * Copyright (C) 2014 Andrew Comminos
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package se.lublin.mumla;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.view.Gravity;
import android.view.KeyEvent;

import androidx.annotation.NonNull;
import androidx.preference.PreferenceManager;

import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import se.lublin.humla.Constants;

/**
 * Singleton settings class for universal access to the app's preferences.
 *
 * @author morlunk
 */
public class Settings {
    private static final String TAG = Settings.class.getName();

    public static final String PREF_INPUT_METHOD = "audioInputMethod";
    public static final Set<String> ARRAY_INPUT_METHODS;
    /** Voice activity transmits depending on the amplitude of user input. */
    public static final String ARRAY_INPUT_METHOD_VOICE = "voiceActivity";
    /** Push to talk transmits on command. */
    public static final String ARRAY_INPUT_METHOD_PTT = "ptt";
    /** Continuous transmits always. */
    public static final String ARRAY_INPUT_METHOD_CONTINUOUS = "continuous";

    // NOTE: When changing DEFAULTs, the default value in the corresponding
    // widget in settings_PAGE.xml must also be changed. It doesn't pick this
    // up itself...

    public static final String PREF_THRESHOLD = "vadThreshold";
    public static final int DEFAULT_THRESHOLD = 50;

    public static final String PREF_PUSH_KEY = "talkKey";
    public static final Integer DEFAULT_PUSH_KEY = -1;
    /** IW2DPO 23-12-2026-1: PTT key of the Hytera P50 Pro, used there when no key was saved. */
    public static final int DEFAULT_PUSH_KEY_P50_PRO = KeyEvent.KEYCODE_F2;

    // IW2DPO: tasti volume configurabili (0 = nessun tasto)
    public static final String PREF_VOLUME_UP_KEY = "volumeUpKey";
    public static final String PREF_VOLUME_DOWN_KEY = "volumeDownKey";
    public static final int DEFAULT_VOLUME_KEY = 0;

    public static final String PREF_HOT_CORNER_KEY = "hotCorner";
    public static final String ARRAY_HOT_CORNER_NONE = "none";
    public static final String ARRAY_HOT_CORNER_TOP_LEFT = "topLeft";
    public static final String ARRAY_HOT_CORNER_BOTTOM_LEFT = "bottomLeft";
    public static final String ARRAY_HOT_CORNER_TOP_RIGHT = "topRight";
    public static final String ARRAY_HOT_CORNER_BOTTOM_RIGHT = "bottomRight";
    public static final String DEFAULT_HOT_CORNER = ARRAY_HOT_CORNER_NONE;

    public static final String PREF_PUSH_BUTTON_HIDE_KEY = "hidePtt";
    public static final Boolean DEFAULT_PUSH_BUTTON_HIDE = true; // IW2DPO: pulsante PTT nascosto di default

    public static final String PREF_PTT_TOGGLE = "togglePtt";
    public static final Boolean DEFAULT_PTT_TOGGLE = false;

    public static final String PREF_INPUT_RATE = "input_quality";
    public static final String DEFAULT_RATE = "48000";

    public static final String PREF_INPUT_QUALITY = "input_bitrate";
    public static final int DEFAULT_INPUT_QUALITY = 20000;

    public static final String PREF_AMPLITUDE_BOOST = "inputVolume";
    public static final Integer DEFAULT_AMPLITUDE_BOOST = 100;

    public static final String PREF_CHAT_NOTIFY = "chatNotify";
    public static final Boolean DEFAULT_CHAT_NOTIFY = true;

    public static final String PREF_USE_TTS = "useTts";
    public static final Boolean DEFAULT_USE_TTS = true;

    public static final String PREF_SHORT_TTS_MESSAGES = "shortTtsMessages";
    public static final boolean DEFAULT_SHORT_TTS_MESSAGES = false;

    public static final String PREF_AUTO_RECONNECT = "autoReconnect";
    public static final Boolean DEFAULT_AUTO_RECONNECT = true;

    /** IW2DPO: connect automatically to the last used server on app launch, and keep watching
     * the connection, reconnecting on its own if it drops. */
    public static final String PREF_AUTOCONNECT_ENABLED = "autoconnect_enabled";
    public static final boolean DEFAULT_AUTOCONNECT_ENABLED = true;

    /** IW2DPO: database ID of the server we last successfully connected to, kept up to date
     * automatically (not user-facing) so we know what to log back into. */
    public static final String PREF_LAST_SERVER_ID = "last_server_id";
    public static final long DEFAULT_LAST_SERVER_ID = -1L;

    public static final String PREF_THEME = "theme";
    public static final String PREF_LANGUAGE = "language";

    public static final String PREF_PTT_BUTTON_HEIGHT = "pttButtonHeight";
    public static final int DEFAULT_PTT_BUTTON_HEIGHT = 150;

    /**
     * The DB identifier for the default certificate.
     * @see se.lublin.mumla.db.DatabaseCertificate
     */
    public static final String PREF_CERT_ID = "certificateId";

    public static final String PREF_DEFAULT_USERNAME = "defaultUsername";
    public static final String DEFAULT_DEFAULT_USERNAME = "Mumla_User"; // funny var name

    public static final String PREF_FORCE_TCP = "forceTcp";
    public static final Boolean DEFAULT_FORCE_TCP = false;

    public static final String PREF_USE_TOR = "useTor";
    public static final Boolean DEFAULT_USE_TOR = false;

    public static final String PREF_DISABLE_OPUS = "disableOpus";
    public static final Boolean DEFAULT_DISABLE_OPUS = false;

    public static final String PREF_MUTED = "muted";
    public static final Boolean DEFAULT_MUTED = false;

    public static final String PREF_DEAFENED = "deafened";
    public static final Boolean DEFAULT_DEAFENED = false;

    public static final String PREF_FIRST_RUN = "firstRun";
    public static final Boolean DEFAULT_FIRST_RUN = true;

    public static final String PREF_LOAD_IMAGES = "load_images";
    public static final boolean DEFAULT_LOAD_IMAGES = true;

    public static final String PREF_FRAMES_PER_PACKET = "audio_per_packet";
    public static final String DEFAULT_FRAMES_PER_PACKET = "2";

    public static final String PREF_HALF_DUPLEX = "half_duplex";
    public static final boolean DEFAULT_HALF_DUPLEX = false;

    public static final String PREF_RELEASE_BEEP = "release_beep_enabled";
    public static final boolean DEFAULT_RELEASE_BEEP = true;

    public static final String PREF_RELEASE_BEEP_VOLUME = "release_beep_volume";
    public static final int DEFAULT_RELEASE_BEEP_VOLUME = 40;

    /** IW2DPO: TX end beep sound, "dtmf" or "single_tone". */
    public static final String PREF_RELEASE_BEEP_SOUND = "release_beep_sound";
    public static final String ARRAY_RELEASE_BEEP_SOUND_DTMF = "dtmf";
    public static final String ARRAY_RELEASE_BEEP_SOUND_SINGLE_TONE = "single_tone";
    public static final String DEFAULT_RELEASE_BEEP_SOUND = ARRAY_RELEASE_BEEP_SOUND_SINGLE_TONE;

    public static final String PREF_HANDSET_MODE = "handset_mode";
    public static final boolean DEFAULT_HANDSET_MODE = false;

    /** IW2DPO 25-11-2026-1: Bluetooth (SCO) option chosen by the user in the channel menu.
     * It is SAVED, so it survives BT out of range, server change and POC power off/on. */
    public static final String PREF_BLUETOOTH_SCO = "iw2dpo_bluetooth_sco";
    public static final boolean DEFAULT_BLUETOOTH_SCO = false;

    public static final String PREF_PTT_SOUND = "ptt_sound";
    public static final boolean DEFAULT_PTT_SOUND = false;

    /** IW2DPO: local tones on PTT press (ready / not ready to talk), local loudspeaker only. */
    public static final String PREF_LOCAL_TONES = "local_tones_enabled";
    public static final boolean DEFAULT_LOCAL_TONES = true;

    /** IW2DPO: local tones level, percentage (1-100) of full scale. */
    public static final String PREF_LOCAL_TONES_VOLUME = "local_tones_volume";
    public static final int DEFAULT_LOCAL_TONES_VOLUME = 7; // IW2DPO 16-11-2026-4: 7 %

    /** IW2DPO 22-11-2026-3: INCOMING TONE (2300 Hz 90 ms, pause 90 ms, 2300 Hz 90 ms)
     * played when a channel becomes active (someone starts talking). */
    public static final String PREF_INCOMING_TONE = "incoming_tone_enabled";
    public static final boolean DEFAULT_INCOMING_TONE = true;

    /** IW2DPO 30-12-2026-1: INCOMING TONE filter in ms ("0" = OFF, "500", "1000").
     * If the channel was free for less than this time, the tone is not played. */
    public static final String PREF_INCOMING_TONE_FILTER = "incoming_tone_filter";
    public static final String DEFAULT_INCOMING_TONE_FILTER = "0";

    /** IW2DPO: PTT release debouncing delay in ms ("0" = OFF, "100", "500"). */
    /** IW2DPO: KEYLOCK screen: "auto" (only radios with touch screen), "on", "off". */
    public static final String PREF_KEYLOCK_MODE = "keylock_mode";
    public static final String KEYLOCK_MODE_AUTO = "auto";
    public static final String KEYLOCK_MODE_ON = "on";
    public static final String KEYLOCK_MODE_OFF = "off";
    public static final String DEFAULT_KEYLOCK_MODE = KEYLOCK_MODE_OFF; // IW2DPO 18-11-2026-1: OFF

    /** IW2DPO: KEYLOCK unlock code, exactly 4 digits. */
    public static final String PREF_KEYLOCK_CODE = "keylock_code";
    public static final String DEFAULT_KEYLOCK_CODE = "1234";

    public static final String PREF_PTT_DEBOUNCE = "ptt_debounce";
    public static final String DEFAULT_PTT_DEBOUNCE = "100"; // IW2DPO 16-11-2026-4: ON, 100 ms

    /** IW2DPO 19-11-2026-1: TX TIMEOUT, max continuous PTT transmission in seconds, 0 = OFF. */
    public static final String PREF_TX_TIMEOUT = "tx_timeout";
    public static final String DEFAULT_TX_TIMEOUT = "120"; // 2 minutes

    public static final String PREF_PREPROCESSOR_ENABLED = "preprocessor_enabled";
    public static final boolean DEFAULT_PREPROCESSOR_ENABLED = false; // IW2DPO: Input pre-processing OFF di default

    public static final String PREF_ECHO_CANCELLATION_METHOD = "echo_cancellation_method";
    public static final String DEFAULT_ECHO_CANCELLATION_METHOD = "none";

    public static final String PREF_STAY_AWAKE = "stay_awake";
    public static final boolean DEFAULT_STAY_AWAKE = false;

    public static final String PREF_SHOW_USER_COUNT = "show_user_count";
    public static final boolean DEFAULT_SHOW_USER_COUNT = false;

    public static final String PREF_START_UP_IN_PINNED_MODE = "startUpInPinnedMode";
    public static final boolean DEFAULT_START_UP_IN_PINNED_MODE = false;

    public static final String PREF_NEWS_SHOWN_VERSIONS = "newsShownVersions";

    static {
        ARRAY_INPUT_METHODS = new HashSet<String>();
        ARRAY_INPUT_METHODS.add(ARRAY_INPUT_METHOD_VOICE);
        ARRAY_INPUT_METHODS.add(ARRAY_INPUT_METHOD_PTT);
        ARRAY_INPUT_METHODS.add(ARRAY_INPUT_METHOD_CONTINUOUS);
    }

    private final SharedPreferences preferences;

    public static Settings getInstance(Context context) {
        return new Settings(context);
    }

    private Settings(Context ctx) {
        preferences = PreferenceManager.getDefaultSharedPreferences(ctx);
    }

    public String getInputMethod() {
        String method = preferences.getString(PREF_INPUT_METHOD, ARRAY_INPUT_METHOD_PTT);
        if(!ARRAY_INPUT_METHODS.contains(method)) {
            // Set default method for users who used to use handset mode before removal.
            method = ARRAY_INPUT_METHOD_PTT;
        }
        return method;
    }

    /**
     * Converts the preference input method value to the one used to connect to a server via Humla.
     * @return An input method value used to instantiate a Humla service.
     */
    public int getHumlaInputMethod() {
        String inputMethod = getInputMethod();
        if (ARRAY_INPUT_METHOD_VOICE.equals(inputMethod)) {
            return Constants.TRANSMIT_VOICE_ACTIVITY;
        } else if (ARRAY_INPUT_METHOD_PTT.equals(inputMethod)) {
            return Constants.TRANSMIT_PUSH_TO_TALK;
        } else if (ARRAY_INPUT_METHOD_CONTINUOUS.equals(inputMethod)) {
            return Constants.TRANSMIT_CONTINUOUS;
        }
        throw new RuntimeException("Could not convert input method '" + inputMethod + "' to a Humla input method id!");
    }

    public void setInputMethod(String inputMethod) {
        if(ARRAY_INPUT_METHOD_VOICE.equals(inputMethod) ||
                ARRAY_INPUT_METHOD_PTT.equals(inputMethod) ||
                ARRAY_INPUT_METHOD_CONTINUOUS.equals(inputMethod)) {
            preferences.edit().putString(PREF_INPUT_METHOD, inputMethod).apply();
        } else {
            throw new RuntimeException("Invalid input method " + inputMethod);
        }
    }

    public int getInputSampleRate() {
        return Integer.parseInt(preferences.getString(Settings.PREF_INPUT_RATE, DEFAULT_RATE));
    }

    public int getInputQuality() {
        return preferences.getInt(Settings.PREF_INPUT_QUALITY, DEFAULT_INPUT_QUALITY);
    }

    public float getAmplitudeBoostMultiplier() {
        return (float)preferences.getInt(Settings.PREF_AMPLITUDE_BOOST, DEFAULT_AMPLITUDE_BOOST)/100;
    }

    public float getDetectionThreshold() {
        return (float)preferences.getInt(PREF_THRESHOLD, DEFAULT_THRESHOLD)/100;
    }

    public int getPushToTalkKey() {
        // IW2DPO 23-12-2026-1: F2 by default on the Hytera P50 Pro only
        return preferences.getInt(PREF_PUSH_KEY,
                isHyteraP50Pro() ? DEFAULT_PUSH_KEY_P50_PRO : DEFAULT_PUSH_KEY);
    }

    /** IW2DPO 21-12-2026-2: the P50 Pro reports itself as "HYT-P50 Pro" / "HYT-P50_Pro". */
    public static boolean isHyteraP50Pro() {
        for (String name : new String[]{Build.MODEL, Build.DEVICE, Build.PRODUCT}) {
            if (name == null) {
                continue;
            }
            final String n = name.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
            if (n.contains("HYT") && n.contains("P50PRO")) {
                return true;
            }
        }
        return false;
    }

    public int getVolumeUpKey() {
        return preferences.getInt(PREF_VOLUME_UP_KEY, DEFAULT_VOLUME_KEY);
    }

    public int getVolumeDownKey() {
        return preferences.getInt(PREF_VOLUME_DOWN_KEY, DEFAULT_VOLUME_KEY);
    }

    public String getHotCorner() {
        return preferences.getString(PREF_HOT_CORNER_KEY, DEFAULT_HOT_CORNER);
    }

    /**
     * Returns whether or not the hot corner is enabled.
     * @return true if a hot corner should be shown.
     */
    public boolean isHotCornerEnabled() {
        return !ARRAY_HOT_CORNER_NONE.equals(preferences.getString(PREF_HOT_CORNER_KEY, DEFAULT_HOT_CORNER));
    }

    /**
     * Returns the view gravity of the hot corner, or 0 if hot corner is disabled.
     * @return A {@link android.view.Gravity} value, or 0 if disabled.
     */
    public int getHotCornerGravity() {
        String hc = getHotCorner();
        if(ARRAY_HOT_CORNER_BOTTOM_LEFT.equals(hc)) {
            return Gravity.LEFT | Gravity.BOTTOM;
        } else if(ARRAY_HOT_CORNER_BOTTOM_RIGHT.equals(hc)) {
            return Gravity.RIGHT | Gravity.BOTTOM;
        } else if(ARRAY_HOT_CORNER_TOP_LEFT.equals(hc)) {
            return Gravity.LEFT | Gravity.TOP;
        } else if(ARRAY_HOT_CORNER_TOP_RIGHT.equals(hc)) {
            return Gravity.RIGHT | Gravity.TOP;
        }
        return 0;
    }


    /* @return the height of PTT button */
    public int getPTTButtonHeight() {
        return preferences.getInt(Settings.PREF_PTT_BUTTON_HEIGHT, DEFAULT_PTT_BUTTON_HEIGHT);
    }

    /**
     * Returns a database identifier for the default certificate, or a negative number if there is
     * no default certificate set.
     * @return The default certificate's ID, or a negative integer if not set.
     */
    public long getDefaultCertificate() {
        return preferences.getLong(PREF_CERT_ID, -1);
    }

    public String getDefaultUsername() {
        return preferences.getString(PREF_DEFAULT_USERNAME, DEFAULT_DEFAULT_USERNAME);
    }

    public boolean isPushToTalkToggle() {
        return preferences.getBoolean(PREF_PTT_TOGGLE, DEFAULT_PTT_TOGGLE);
    }

    public boolean isPushToTalkButtonShown() {
        return !preferences.getBoolean(PREF_PUSH_BUTTON_HIDE_KEY, DEFAULT_PUSH_BUTTON_HIDE);
    }

    public boolean isChatNotifyEnabled() {
        return preferences.getBoolean(PREF_CHAT_NOTIFY, DEFAULT_CHAT_NOTIFY);
    }

    public boolean isTextToSpeechEnabled() {
        return preferences.getBoolean(PREF_USE_TTS, DEFAULT_USE_TTS);
    }

    public boolean isShortTextToSpeechMessagesEnabled() {
        return preferences.getBoolean(PREF_SHORT_TTS_MESSAGES, DEFAULT_SHORT_TTS_MESSAGES);
    }

    public boolean isAutoReconnectEnabled() {
        return preferences.getBoolean(PREF_AUTO_RECONNECT, DEFAULT_AUTO_RECONNECT);
    }

    /** IW2DPO: whether to connect automatically to the last used server on launch, and keep
     * watching/restoring that connection while the app runs. */
    public boolean isAutoconnectEnabled() {
        return preferences.getBoolean(PREF_AUTOCONNECT_ENABLED, DEFAULT_AUTOCONNECT_ENABLED);
    }

    /** IW2DPO: database ID of the server we last successfully connected to, or -1 if none. */
    public long getLastServerId() {
        return preferences.getLong(PREF_LAST_SERVER_ID, DEFAULT_LAST_SERVER_ID);
    }

    /** IW2DPO: records the server we just successfully connected to, so a future launch (or
     * the reconnect watchdog) knows what to log back into. */
    public void setLastServerId(long id) {
        preferences.edit().putLong(PREF_LAST_SERVER_ID, id).apply();
    }

    public boolean isTcpForced() {
        return preferences.getBoolean(PREF_FORCE_TCP, DEFAULT_FORCE_TCP);
    }

    public boolean isOpusDisabled() {
        return preferences.getBoolean(PREF_DISABLE_OPUS, DEFAULT_DISABLE_OPUS);
    }

    public boolean isTorEnabled() {
        return preferences.getBoolean(PREF_USE_TOR, DEFAULT_USE_TOR);
    }
    public void disableTor() {
        preferences.edit().putBoolean(PREF_USE_TOR, false).apply();
    }

    public boolean isMuted() {
        return preferences.getBoolean(PREF_MUTED, DEFAULT_MUTED);
    }

    public boolean isDeafened() {
        return preferences.getBoolean(PREF_DEAFENED, DEFAULT_DEAFENED);
    }

    public boolean isFirstRun() {
        return preferences.getBoolean(PREF_FIRST_RUN, DEFAULT_FIRST_RUN);
    }

    public boolean shouldLoadExternalImages() {
        return preferences.getBoolean(PREF_LOAD_IMAGES, DEFAULT_LOAD_IMAGES);
    }

    public void setMutedAndDeafened(boolean muted, boolean deafened) {
        preferences.edit().putBoolean(PREF_MUTED, muted || deafened).putBoolean(PREF_DEAFENED, deafened).apply();
    }

    public void setFirstRun(boolean run) {
        preferences.edit().putBoolean(PREF_FIRST_RUN, run).apply();
    }

    public int getFramesPerPacket() {
        return Integer.parseInt(preferences.getString(PREF_FRAMES_PER_PACKET, DEFAULT_FRAMES_PER_PACKET));
    }

    public boolean isHalfDuplex() {
        return preferences.getBoolean(PREF_HALF_DUPLEX, DEFAULT_HALF_DUPLEX);
    }

    public boolean isReleaseBeepEnabled() {
        return preferences.getBoolean(PREF_RELEASE_BEEP, DEFAULT_RELEASE_BEEP);
    }

    public int getReleaseBeepVolume() {
        return preferences.getInt(PREF_RELEASE_BEEP_VOLUME, DEFAULT_RELEASE_BEEP_VOLUME);
    }

    public String getReleaseBeepSound() {
        return preferences.getString(PREF_RELEASE_BEEP_SOUND, DEFAULT_RELEASE_BEEP_SOUND);
    }

    public boolean isHandsetMode() {
        return preferences.getBoolean(PREF_HANDSET_MODE, DEFAULT_HANDSET_MODE);
    }

    /** IW2DPO 25-11-2026-1: true if the user enabled the Bluetooth option (saved). */
    public boolean isBluetoothScoEnabled() {
        return preferences.getBoolean(PREF_BLUETOOTH_SCO, DEFAULT_BLUETOOTH_SCO);
    }

    /** IW2DPO 25-11-2026-1: saves the Bluetooth option chosen by the user. */
    public void setBluetoothScoEnabled(boolean enabled) {
        preferences.edit().putBoolean(PREF_BLUETOOTH_SCO, enabled).apply();
    }

    public boolean isPttSoundEnabled() {
        return preferences.getBoolean(PREF_PTT_SOUND, DEFAULT_PTT_SOUND);
    }

    /** IW2DPO: @return KEYLOCK mode: "auto", "on" or "off". */
    public String getKeylockMode() {
        return preferences.getString(PREF_KEYLOCK_MODE, DEFAULT_KEYLOCK_MODE);
    }

    /** IW2DPO: @return the 4-digit KEYLOCK code ("1234" if not set or not valid). */
    public String getKeylockCode() {
        String code = preferences.getString(PREF_KEYLOCK_CODE, DEFAULT_KEYLOCK_CODE);
        return isValidKeylockCode(code) ? code : DEFAULT_KEYLOCK_CODE;
    }

    /** IW2DPO: @return true if the code is exactly 4 digits (0-9). */
    public static boolean isValidKeylockCode(String code) {
        return code != null && code.matches("[0-9]{4}");
    }

    /** IW2DPO: @return true if the local ready / not ready tones are played on PTT press. */
    public boolean isLocalTonesEnabled() {
        return preferences.getBoolean(PREF_LOCAL_TONES, DEFAULT_LOCAL_TONES);
    }

    /** IW2DPO: @return local tones level, 1-100 % of full scale. */
    public int getLocalTonesVolume() {
        return preferences.getInt(PREF_LOCAL_TONES_VOLUME, DEFAULT_LOCAL_TONES_VOLUME);
    }

    /** IW2DPO 22-11-2026-3: @return true if the INCOMING TONE is played when a channel
     * becomes active (Settings > Audio > Incoming audio beep). */
    public boolean isIncomingToneEnabled() {
        return preferences.getBoolean(PREF_INCOMING_TONE, DEFAULT_INCOMING_TONE);
    }

    /** IW2DPO 30-12-2026-1: @return INCOMING TONE filter in ms, 0 = OFF
     * (Settings > Audio > Incoming audio beep filter). */
    public int getIncomingToneFilterMs() {
        try {
            return Integer.parseInt(preferences.getString(PREF_INCOMING_TONE_FILTER,
                    DEFAULT_INCOMING_TONE_FILTER));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** IW2DPO: @return PTT release debouncing delay in ms, 0 = OFF. */
    public int getPttDebounceMs() {
        try {
            return Integer.parseInt(preferences.getString(PREF_PTT_DEBOUNCE, DEFAULT_PTT_DEBOUNCE));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** IW2DPO 19-11-2026-1: @return TX TIMEOUT in seconds, 0 = OFF. */
    public int getTxTimeoutSec() {
        try {
            return Integer.parseInt(preferences.getString(PREF_TX_TIMEOUT, DEFAULT_TX_TIMEOUT));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public boolean isPreprocessorEnabled() {
        return preferences.getBoolean(PREF_PREPROCESSOR_ENABLED, DEFAULT_PREPROCESSOR_ENABLED);
    }

    public String getEchoCancellationMethod() {
        return preferences.getString(PREF_ECHO_CANCELLATION_METHOD, DEFAULT_ECHO_CANCELLATION_METHOD);
    }

    public boolean shouldStayAwake() {
        return preferences.getBoolean(PREF_STAY_AWAKE, DEFAULT_STAY_AWAKE);
    }

    public void setDefaultCertificateId(long defaultCertificateId) {
        preferences.edit().putLong(PREF_CERT_ID, defaultCertificateId).apply();
    }

    public void disableCertificate() {
        preferences.edit().putLong(PREF_CERT_ID, -1).apply();
    }

    public boolean isUsingCertificate() {
        return getDefaultCertificate() >= 0;
    }

    /**
     * @return true if the user count should be shown next to channels.
     */
    public boolean shouldShowUserCount() {
        return preferences.getBoolean(PREF_SHOW_USER_COUNT, DEFAULT_SHOW_USER_COUNT);
    }

    public boolean shouldStartUpInPinnedMode() {
        return preferences.getBoolean(PREF_START_UP_IN_PINNED_MODE, DEFAULT_START_UP_IN_PINNED_MODE);
    }

    public Set<String> getNewsShownVersions() {
        return preferences.getStringSet(PREF_NEWS_SHOWN_VERSIONS, new HashSet<>());
    }

    public void addNewsShownVersions(@NonNull List<String> versions) {
        // Making a copy; getStringSet docs states that the returned set must not be modified
        Set<String> shownVersions = new HashSet<>(preferences.getStringSet(PREF_NEWS_SHOWN_VERSIONS, new HashSet<>()));
        for (Iterator<String> it = versions.iterator(); it.hasNext(); ) {
            String s = it.next();
            if (s == null || s.isEmpty()) {
                it.remove();
            }
        }
        if (shownVersions.addAll(versions)) {
            preferences.edit().putStringSet(PREF_NEWS_SHOWN_VERSIONS, shownVersions).apply();
        }
    }

    public void resetNewsShownVersion() {
        preferences.edit().putStringSet(PREF_NEWS_SHOWN_VERSIONS, new HashSet<>()).apply();
    }

}
