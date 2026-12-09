package zorro.dimyon.calleridentity.services;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.telecom.Call;
import android.telecom.CallScreeningService;
import android.telecom.Connection;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.preference.PreferenceManager;

import org.json.JSONObject;

import java.util.concurrent.atomic.AtomicBoolean;

import zorro.dimyon.calleridentity.helpers.CallsControlHelper;
import zorro.dimyon.calleridentity.helpers.ContactUtils;
import zorro.dimyon.calleridentity.helpers.NotificationHelper;

public class ScreeningService extends CallScreeningService {
    private static final String TAG = "MADARA";

    /** If a spam lookup is not finished by then, let the call ring rather than leave it hanging. */
    private static final long DECISION_TIMEOUT_MS = 4500;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    /** Makes sure respondToCall is called exactly once per call. */
    private final class CallGate {
        private final Call.Details details;
        private final AtomicBoolean done = new AtomicBoolean(false);

        CallGate(Call.Details details) {
            this.details = details;
        }

        boolean isDone() {
            return done.get();
        }

        void allow() {
            if (done.compareAndSet(false, true)) {
                respondToCall(details, new CallResponse.Builder().build());
            }
        }

        void block() {
            if (done.compareAndSet(false, true)) {
                respondToCall(details, new CallResponse.Builder()
                        .setDisallowCall(true)
                        .setRejectCall(true)
                        .build());
            }
        }
    }

    @Override
    public void onScreenCall(@NonNull Call.Details callDetails) {

        CallGate gate = new CallGate(callDetails);
        Uri handle = callDetails.getHandle();
        String phoneNumber = handle == null ? null : handle.getSchemeSpecificPart();

        // Private / hidden numbers have no handle: nothing to look up, just let the call through.
        if (phoneNumber == null || phoneNumber.isEmpty()) {
            gate.allow();
            return;
        }

        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this);

        if (callDetails.getCallDirection() == Call.Details.DIRECTION_INCOMING) {
            screenIncoming(callDetails, gate, preferences, phoneNumber);
        } else {
            gate.allow(); // outgoing calls are never blocked
            screenOutgoing(preferences, phoneNumber);
        }
    }

    private void screenIncoming(Call.Details callDetails, CallGate gate, SharedPreferences preferences, String phoneNumber) {

        if (preferences.getBoolean("reject_all_incoming_calls", false)) {
            gate.block();
            return;
        }

        final boolean rejectUnknown = preferences.getBoolean("reject_unknown_incoming_calls", false);
        final boolean blockAll = preferences.getBoolean("block_all_spammers", false);
        final boolean blockTop = preferences.getBoolean("block_top_spammers", false);
        final boolean popupForContacts = preferences.getBoolean("is_incoming_floating_allowed_for_contacts_too", false);

        boolean mustDecideBeforeRinging = rejectUnknown || blockAll || blockTop;
        if (mustDecideBeforeRinging) {
            mainHandler.postDelayed(gate::allow, DECISION_TIMEOUT_MS); // fail open
        } else {
            gate.allow(); // nothing to wait for, answer the system straight away
        }

        CallsControlHelper controlHelper = new CallsControlHelper(this, phoneNumber);

        ContactUtils.getContactNameByPhoneNumber(this, phoneNumber, contactName -> {

            boolean inContacts = !contactName.isEmpty();

            if (inContacts) {
                gate.allow();
                if (popupForContacts) {
                    showFloatingCallerInfoWindow(null, phoneNumber, contactName);
                }
                return;
            }

            if (rejectUnknown) {
                gate.block();
                return;
            }

            if (blockAll && isNumberVerificationFailed(callDetails)) {
                gate.block(); // caller-ID spoofing detected by the carrier
                return;
            }

            controlHelper.getCallerInfo(callerInfo -> {
                boolean shouldBlock = blockAll
                        ? CallsControlHelper.isSpam(callerInfo)
                        : (blockTop && CallsControlHelper.isTopSpam(callerInfo));

                if (shouldBlock && !gate.isDone()) {
                    gate.block();
                    NotificationHelper.showBlockedCallNotification(this, callerInfo, phoneNumber);
                } else {
                    gate.allow();
                    showFloatingCallerInfoWindow(callerInfo, phoneNumber, contactName);
                }
            });
        });
    }

    private void screenOutgoing(SharedPreferences preferences, String phoneNumber) {
        if (!preferences.getBoolean("is_outgoing_floating_allowed_for_unknown_numbers", false)) {
            return;
        }

        ContactUtils.getContactNameByPhoneNumber(this, phoneNumber, contactName -> {
            if (contactName.isEmpty()) {
                new CallsControlHelper(this, phoneNumber).getCallerInfo(
                        callerInfo -> showFloatingCallerInfoWindow(callerInfo, phoneNumber, contactName));
            }
        });
    }

    private boolean isNumberVerificationFailed(Call.Details callDetails) {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                && callDetails.getCallerNumberVerificationStatus() == Connection.VERIFICATION_STATUS_FAILED;
    }

    //    ----------------------------------------------------------------------------------------------

    private void showFloatingCallerInfoWindow(JSONObject callerInfo, String phoneNumber, String contactName) {

        String callerName = contactName.isEmpty() ? phoneNumber : contactName;
        String address = contactName.isEmpty() ? "" : phoneNumber;
        String profileImage = "";
        boolean isSpam = false;
        String spamType = "";

        if (callerInfo != null) {
            callerName = callerInfo.optString("callerName", callerName);
            address = callerInfo.optString("address", "");
            profileImage = callerInfo.optString("callerProfileImageLink", "");
            isSpam = callerInfo.optBoolean("isSpamCall", false);
            spamType = callerInfo.optString("spamType", "");
        }

        Intent intent = new Intent(this, PopupService.class);
        intent.putExtra("callerName", callerName);
        intent.putExtra("phoneNumber", phoneNumber);
        intent.putExtra("callerProfileImageLink", profileImage);
        intent.putExtra("address", address);
        intent.putExtra("isSpamCall", isSpam);
        intent.putExtra("spamType", spamType);

        try {
            startForegroundService(intent);
        } catch (RuntimeException e) {
            // Android 12+ can refuse to start a foreground service from the background
            Log.e(TAG, "Could not show caller popup", e);
        }
    }
}
