package com.medcare.symptomchecker.activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.medcare.symptomchecker.dialog.DisclaimerPopup;
import com.medcare.symptomchecker.R;

public class DisplayResponseActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_result);

        Intent intent = getIntent();
        String responseData = intent.getStringExtra("response_data");

        TextView responseTextView = findViewById(R.id.response_text_view);
        responseTextView.setText(responseData);

        ImageView backButton = findViewById(R.id.back_button);
        backButton.setOnClickListener(v -> finish());

        String disclaimerText ="WARNING!\n" +
                "Never disregard professional medical advice or delay seeking it because of something you read in this app.\n" +
                "Although every effort has been made to provide accurate and up-to-date information, the app does not guarantee the accuracy, completeness, or reliability of any information provided. " +
                "Therefore, the developer of this app is not responsible for any direct or indirect consequences that may result from using this app or the information contained within it. " +
                "It is always recommended to consult a qualified healthcare professional for any medical advice, diagnosis, or treatment.";
        DisclaimerPopup popup = new DisclaimerPopup(DisplayResponseActivity.this, disclaimerText);
        popup.show();
    }
}

