package zorro.dimyon.calleridentity.helpers;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Locale;

/**
 * Looks up caller details and answers "is this spam?". It never answers the call itself:
 * that decision (and the single required respondToCall) lives in ScreeningService.
 */
public class CallsControlHelper {

    private static final String TAG = "MADARA";
    private final Context context;
    private final String phoneNumber;
    private final String countryNameCode;

    public interface OnDataReceivedListener {
        void onReceived(JSONObject callerInfo);
    }

    public CallsControlHelper(Context context, String phoneNumber) {
        this(context, phoneNumber, new LoginSaverPrefHelper(context).getCountryNameCode());
    }

    public CallsControlHelper(Context context, String phoneNumber, String countryNameCode) {
        this.context = context.getApplicationContext();
        this.phoneNumber = phoneNumber;
        this.countryNameCode = countryNameCode;
    }

    public static boolean isSpam(JSONObject callerInfo) {
        return callerInfo != null && callerInfo.optBoolean("isSpamCall", false);
    }

    public static boolean isTopSpam(JSONObject callerInfo) {
        return isSpam(callerInfo)
                && callerInfo.optString("spamType", "").toLowerCase(Locale.ROOT).contains("top");
    }

    public void getCallerInfo(OnDataReceivedListener listener) {

        GetPhoneNumberInfo getPhoneNumberInfo = new GetPhoneNumberInfo(context, phoneNumber, countryNameCode);

        getPhoneNumberInfo.getNumberInfo((isSuccessful, message, numberInfo) -> {

            if (!isSuccessful) {
                if (message != null && message.toLowerCase(Locale.ROOT).contains("unauthorized")) {
                    // Token was rejected: forget it so the UI asks the user to log in again
                    new LoginSaverPrefHelper(context).clearApiKey();
                }
                listener.onReceived(null);
                return;
            }

            try {
                JSONArray data = numberInfo.optJSONArray("data");
                if (data == null || data.length() == 0) {
                    listener.onReceived(null);
                    return;
                }

                JSONObject firstData = data.getJSONObject(0);
                JSONObject callerInfo = new JSONObject();

                callerInfo.put("callerName", firstData.optString("name", phoneNumber));

                if (firstData.has("image")) {
                    callerInfo.put("callerProfileImageLink", firstData.getString("image"));
                }

                JSONArray addresses = firstData.optJSONArray("addresses");
                if (addresses != null && addresses.length() > 0) {
                    JSONObject first = addresses.getJSONObject(0);
                    if (first.has("city")) {
                        String address = first.getString("city");
                        if (first.has("countryCode")) {
                            address += ", " + CustomMethods.getCountryNameByCountryNameCode(first.getString("countryCode"));
                        }
                        callerInfo.put("address", address);
                    }
                }

                JSONObject spamInfo = firstData.optJSONObject("spamInfo");
                if (spamInfo != null) {
                    callerInfo.put("isSpamCall", true);
                    if (spamInfo.has("spamScore")) {
                        callerInfo.put("spamScore", spamInfo.getInt("spamScore"));
                    }
                    if (spamInfo.has("spamType")) {
                        callerInfo.put("spamType", spamInfo.getString("spamType"));
                    }
                }

                listener.onReceived(callerInfo);

            } catch (JSONException e) {
                Log.e(TAG, "getCallerInfo: ", e);
                listener.onReceived(null);
            }
        });
    }
}
