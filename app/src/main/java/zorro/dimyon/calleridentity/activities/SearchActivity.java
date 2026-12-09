package zorro.dimyon.calleridentity.activities;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.content.res.AppCompatResources;

import com.bumptech.glide.Glide;
import com.google.android.material.appbar.MaterialToolbar;

import org.json.JSONObject;

import zorro.dimyon.calleridentity.R;
import zorro.dimyon.calleridentity.databinding.ActivitySearchBinding;
import zorro.dimyon.calleridentity.helpers.CallsControlHelper;
import zorro.dimyon.calleridentity.helpers.CustomMethods;

public class SearchActivity extends AppCompatActivity {

    private static final String TAG = "MADARA";

    private ActivitySearchBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySearchBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        MaterialToolbar toolbar = findViewById(R.id.toolbar_include);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.search_activity_title);
        }
        toolbar.setTitleCentered(true);
        toolbar.setNavigationIcon(AppCompatResources.getDrawable(this, R.drawable.arrow_back_24));
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        binding.clearBtn.setOnClickListener(v -> {
            binding.inputPhoneNumberET.setText("");
            CustomMethods.showKeyBoard(this, binding.inputPhoneNumberET);
        });

        binding.inputPhoneNumberET.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_SEARCH) {
                search(binding.inputPhoneNumberET.getText().toString().trim());
                return true;
            }
            return false;
        });
    }

    private void search(String phoneNumber) {

        // Validate first: showing the spinner before validating left it spinning forever on bad input
        if (phoneNumber.isEmpty() || !CustomMethods.isValidPhoneNumber(phoneNumber)) {
            Toast.makeText(this, R.string.invalid_phone_number, Toast.LENGTH_SHORT).show();
            return;
        }

        int dialingCountryCode = CustomMethods.getCountryCode(this, phoneNumber);
        if (dialingCountryCode == -1) {
            Toast.makeText(this, R.string.invalid_phone_number, Toast.LENGTH_SHORT).show();
            return;
        }

        CustomMethods.hideKeyboard(this, binding.inputPhoneNumberET);
        binding.numberInfoCard.setVisibility(View.GONE);
        binding.loaderProgressBar.setVisibility(View.VISIBLE);

        String countryISOCode = CustomMethods.getISOCodeByDialingCode(dialingCountryCode);

        new CallsControlHelper(this, phoneNumber, countryISOCode).getCallerInfo(callerInfo -> {

            if (isFinishing() || isDestroyed()) {
                return; // user left the screen while the request was running
            }

            binding.loaderProgressBar.setVisibility(View.GONE);
            binding.numberInfoCard.setVisibility(View.VISIBLE);
            showResult(callerInfo, phoneNumber, countryISOCode);
        });
    }

    private void showResult(JSONObject callerInfo, String phoneNumber, String countryISOCode) {

        String countryName = CustomMethods.getCountryNameByCountryNameCode(countryISOCode);

        if (callerInfo == null) {
            Log.d(TAG, "showResult: could not fetch number info");
            binding.numberInfoCard.setBackgroundResource(R.drawable.background_caller_search_card_normal);
            binding.callerNameTV.setText(phoneNumber);
            binding.phoneNumberTV.setText(phoneNumber);
            binding.callerLocationTV.setText(countryName);
            binding.callerProfileIV.setImageResource(R.drawable.verified_user_24);
            binding.spamInfoTV.setVisibility(View.GONE);
            Toast.makeText(this, R.string.lookup_failed, Toast.LENGTH_SHORT).show();
            return;
        }

        String imageLink = callerInfo.optString("callerProfileImageLink", "");
        boolean isSpam = CallsControlHelper.isSpam(callerInfo);

        binding.callerNameTV.setText(callerInfo.optString("callerName", phoneNumber));
        binding.phoneNumberTV.setText(phoneNumber);
        binding.callerLocationTV.setText(callerInfo.optString("address", countryName));

        if (!imageLink.isEmpty()) {
            Glide.with(this)
                    .load(imageLink)
                    .placeholder(R.drawable.verified_user_24)
                    .error(R.drawable.verified_user_24)
                    .into(binding.callerProfileIV);
        } else {
            binding.callerProfileIV.setImageResource(isSpam ? R.drawable.error_outline_24 : R.drawable.verified_user_24);
        }

        if (isSpam) {
            binding.numberInfoCard.setBackgroundResource(R.drawable.background_caller_search_card_danger);
            String spamType = callerInfo.optString("spamType", "");
            binding.spamInfoTV.setText(spamType.isEmpty()
                    ? getString(R.string.spam_number)
                    : getString(R.string.spam_number_with_type, spamType));
            binding.spamInfoTV.setVisibility(View.VISIBLE);
        } else {
            binding.numberInfoCard.setBackgroundResource(R.drawable.background_caller_search_card_normal);
            binding.spamInfoTV.setVisibility(View.GONE);
        }
    }
}
