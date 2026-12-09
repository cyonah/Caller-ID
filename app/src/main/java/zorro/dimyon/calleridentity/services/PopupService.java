package zorro.dimyon.calleridentity.services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.core.app.NotificationCompat;

import com.bumptech.glide.Glide;
import com.google.android.material.imageview.ShapeableImageView;

import zorro.dimyon.calleridentity.BuildConfig;
import zorro.dimyon.calleridentity.R;
import zorro.dimyon.calleridentity.helpers.SwipeDismissLayout;

public class PopupService extends Service {
    private static final int NOTIFICATION_ID = 1;
    private static final String CHANNEL_ID = BuildConfig.APPLICATION_ID + ".PopupServiceChannel";
    private static final String TAG = "MADARA";

    private WindowManager windowManager;
    private View popupView;

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        if (intent == null) {
            stopSelf();
            return START_NOT_STICKY;
        }

        String phoneNumber = nonNull(intent.getStringExtra("phoneNumber"));
        String callerName = nonNull(intent.getStringExtra("callerName"));
        if (callerName.isEmpty()) {
            callerName = phoneNumber;
        }

        // Must be called promptly after startForegroundService()
        startForeground(NOTIFICATION_ID, createNotification(callerName, phoneNumber));

        showPopup(
                callerName,
                nonNull(intent.getStringExtra("address")),
                intent.getBooleanExtra("isSpamCall", false),
                nonNull(intent.getStringExtra("spamType")),
                nonNull(intent.getStringExtra("callerProfileImageLink")));

        return START_NOT_STICKY;
    }

    private static String nonNull(String value) {
        return value == null ? "" : value;
    }

    private void showPopup(String callerName, String address, boolean isSpamCall, String spamType, String profileImageLink) {

        removePopup(); // a second call must not leave the first popup stuck on screen

        DisplayMetrics metrics = getResources().getDisplayMetrics();
        int margin = (int) (16 * metrics.density);
        int maxWidth = (int) (420 * metrics.density);

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                Math.min(metrics.widthPixels - 2 * margin, maxWidth),
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
                        | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                        | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
                PixelFormat.TRANSLUCENT);

        // Top of the screen, so it never covers the answer / decline buttons
        params.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        params.y = (int) (48 * metrics.density);

        FrameLayout tempRoot = new FrameLayout(this);
        LayoutInflater inflater = (LayoutInflater) getSystemService(LAYOUT_INFLATER_SERVICE);
        View view = inflater.inflate(R.layout.floating_caller_info, tempRoot, false);
        popupView = view;

        SwipeDismissLayout card = view.findViewById(R.id.floatingCallerInfoMainLayout);
        TextView callerNameTV = view.findViewById(R.id.callerNameTV);
        TextView callerAddressTV = view.findViewById(R.id.callerAddressTV);
        TextView spamBadgeTV = view.findViewById(R.id.spamBadgeTV);
        ShapeableImageView callerProfileIV = view.findViewById(R.id.callerProfileIV);

        callerNameTV.setText(callerName);

        if (address.isEmpty()) {
            callerAddressTV.setVisibility(View.GONE);
        } else {
            callerAddressTV.setText(address);
        }

        if (isSpamCall) {
            card.setBackgroundResource(R.drawable.background_danger_floating_caller_info);
            spamBadgeTV.setVisibility(View.VISIBLE);
            spamBadgeTV.setText(spamType.isEmpty()
                    ? getString(R.string.spam_badge)
                    : getString(R.string.spam_badge_with_type, spamType));
        }

        if (!profileImageLink.isEmpty()) {
            Glide.with(getApplicationContext())
                    .load(profileImageLink)
                    .placeholder(R.drawable.verified_user_24)
                    .error(isSpamCall ? R.drawable.warning_24 : R.drawable.verified_user_24)
                    .into(callerProfileIV);
        } else if (isSpamCall) {
            callerProfileIV.setImageResource(R.drawable.warning_24);
        }

        card.setOnDismissListener(() -> {
            removePopup();
            stopSelf();
        });

        try {
            windowManager.addView(view, params);
        } catch (Exception e) {
            // Usually: overlay permission was revoked
            Log.e(TAG, "showPopup: ", e);
            popupView = null;
        }
    }

    private void removePopup() {
        if (popupView != null) {
            try {
                if (popupView.isAttachedToWindow()) {
                    windowManager.removeView(popupView);
                }
            } catch (Exception e) {
                Log.e(TAG, "removePopup: ", e);
            }
            popupView = null;
        }
    }

    private Notification createNotification(String callerName, String phoneNumber) {
        createNotificationChannel();

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(callerName)
                .setContentText(phoneNumber)
                .setSmallIcon(R.drawable.notifications_active_24)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .build();
    }

    private void createNotificationChannel() {
        NotificationChannel serviceChannel = new NotificationChannel(
                CHANNEL_ID,
                getString(R.string.popup_channel_name),
                NotificationManager.IMPORTANCE_LOW
        );

        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.createNotificationChannel(serviceChannel);
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        removePopup();
    }
}
