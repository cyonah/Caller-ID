package zorro.dimyon.calleridentity.helpers;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import zorro.dimyon.calleridentity.R;

public class GetPhoneNumberInfo {

    private static final String TAG = "MADARA";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private final Context context;
    private final String phoneNumber;
    private final String countryNameCode;
    private final String apiKey;

    public interface OnFetchedInfoListener {
        void onReceivedResponse(boolean isSuccessful, String message, JSONObject numberInfo);
    }

    public GetPhoneNumberInfo(Context context, String phoneNumber, String countryNameCode) {
        this.context = context.getApplicationContext();
        this.phoneNumber = phoneNumber;
        this.countryNameCode = countryNameCode;
        this.apiKey = new LoginSaverPrefHelper(this.context).getApiKey();
    }

    private void deliver(OnFetchedInfoListener listener, boolean ok, String message, JSONObject info) {
        MAIN.post(() -> listener.onReceivedResponse(ok, message, info));
    }

    public void getNumberInfo(OnFetchedInfoListener listener) {

        if (apiKey.isEmpty() || !CustomMethods.isInternetAvailable(context)) {
            deliver(listener, false, "API key is empty or internet is not available", null);
            return;
        }

        // HttpUrl encodes the query for us. Concatenating the raw number lost the "+" of
        // international numbers (it was read as a space), which broke lookups.
        HttpUrl url = new HttpUrl.Builder()
                .scheme("https")
                .host("search5-noneu.truecaller.com")
                .addPathSegments("v2/search")
                .addQueryParameter("q", phoneNumber)
                .addQueryParameter("countryCode", countryNameCode)
                .addQueryParameter("type", "4")
                .addQueryParameter("locAddr", "")
                .addQueryParameter("encoding", "json")
                .build();

        Request request = new Request.Builder()
                .url(url)
                .addHeader("accept", "application/json")
                .addHeader("authorization", "Bearer " + apiKey)
                .addHeader("accept-encoding", "gzip")
                .addHeader("user-agent", context.getString(R.string.truecaller_user_agent))
                .build();

        NetworkClient.get().newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                Log.e(TAG, "onFailure: ", e);
                deliver(listener, false, String.valueOf(e.getMessage()), null);
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                try (Response r = response) {

                    if (!r.isSuccessful()) {
                        Log.d(TAG, "onResponse unsuccessful: " + r.code());

                        if (r.code() == 401) {
                            deliver(listener, false, "Unauthorized", null);
                        } else if (r.code() == 429) {
                            deliver(listener, false, "Too many requests. Retry after sometime.", null);
                        } else {
                            deliver(listener, false, "Response code: " + r.code(), null);
                        }
                        return;
                    }

                    ResponseBody body = r.body();
                    if (body == null) {
                        deliver(listener, false, "Empty response", null);
                        return;
                    }

                    String responseString = CustomMethods.decodeBody(body.bytes());
                    deliver(listener, true, "Success", new JSONObject(responseString));

                } catch (IOException | JSONException e) {
                    Log.e(TAG, "onResponse: ", e);
                    deliver(listener, false, String.valueOf(e.getMessage()), null);
                }
            }
        });
    }
}
