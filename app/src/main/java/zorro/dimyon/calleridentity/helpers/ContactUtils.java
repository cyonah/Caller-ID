package zorro.dimyon.calleridentity.helpers;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.ContactsContract;
import android.util.Log;

import androidx.core.content.ContextCompat;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ContactUtils {

    private static final String TAG = "MADARA";

    public interface OnContactNameRetrievedListener {
        void onContactNameRetrieved(String contactName);
    }

    private static final ExecutorService executorService = Executors.newSingleThreadExecutor();

    /**
     * Looks the number up through the system's PhoneLookup index, which already handles number
     * formatting differences ("+254 712…" vs "0712…"). The previous version loaded and compared
     * every phone number in the address book on each call, which is slow with large contact lists.
     * Returns an empty string when the number is not saved.
     */
    public static void getContactNameByPhoneNumber(Context context, String phoneNumber, OnContactNameRetrievedListener listener) {
        final Context appContext = context.getApplicationContext();

        executorService.execute(() -> {
            String contactName = "";

            if (ContextCompat.checkSelfPermission(appContext, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
                    && phoneNumber != null && !phoneNumber.isEmpty()) {

                Uri uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(phoneNumber));
                String[] projection = new String[]{ContactsContract.PhoneLookup.DISPLAY_NAME};

                try (Cursor cursor = appContext.getContentResolver().query(uri, projection, null, null, null)) {
                    if (cursor != null && cursor.moveToFirst()) {
                        String name = cursor.getString(0);
                        contactName = name == null ? "" : name;
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Contact lookup failed", e);
                }
            }

            final String result = contactName;
            new Handler(Looper.getMainLooper()).post(() -> listener.onContactNameRetrieved(result));
        });
    }
}
