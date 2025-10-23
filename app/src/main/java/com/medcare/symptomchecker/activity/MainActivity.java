package com.medcare.symptomchecker.activity;

import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.flexbox.FlexWrap;
import com.google.android.flexbox.FlexboxLayoutManager;
import com.medcare.symptomchecker.adapter.ChosenItemsAdapter;
import com.medcare.symptomchecker.R;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    List<String> symptomsRequest = new ArrayList<>();

    private static final String PREDICT_DISEASE_API_URL = "http://10.0.2.2:8080/api/predictor/disease";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        AutoCompleteTextView autoCompleteTextView = findViewById(R.id.autoCompleteTextView);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.dropdown_item, R.id.dropdown_item_text, suggestions);
        autoCompleteTextView.setAdapter(adapter);

        setUpFullDropDown(autoCompleteTextView);
        setUpInputClearButton(autoCompleteTextView);

        handleNotExistedItemEntered(autoCompleteTextView);

        RecyclerView recyclerView = setUpRecyclerViewWithFlexbox();

        List<String> chosenItems = new ArrayList<>();
        ChosenItemsAdapter chosenItemsAdapter = new ChosenItemsAdapter(chosenItems);

        recyclerView.setAdapter(chosenItemsAdapter);

        handleChooseItem(autoCompleteTextView, adapter, chosenItems, chosenItemsAdapter);
        handleDeleteChosenItem(chosenItems, chosenItemsAdapter);

        ImageButton clearAllButton = findViewById(R.id.clearAllButton);
        clearAllButton.setOnClickListener(v -> {
            // Clear the list of selected items in the RecyclerView adapter
            chosenItems.clear();
            symptomsRequest.clear();
            recyclerView.getAdapter().notifyDataSetChanged();

            // Hide the clear button
            clearAllButton.setVisibility(View.GONE);
        });

        predictAndDisplay();
    }

    private void setUpFullDropDown(AutoCompleteTextView autoCompleteTextView) {
        ImageView arrowImageView = findViewById(R.id.arrowImageView);
        arrowImageView.setOnClickListener(v -> autoCompleteTextView.showDropDown());
    }

    private void setUpInputClearButton(AutoCompleteTextView autoCompleteTextView) {
        ImageView clearButton = findViewById(R.id.clearButton);
        clearButton.setOnClickListener(v -> autoCompleteTextView.setText(""));
    }


    private RecyclerView setUpRecyclerViewWithFlexbox() {
        RecyclerView recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));

        FlexboxLayoutManager layoutManager = new FlexboxLayoutManager(this);
        layoutManager.setFlexWrap(FlexWrap.WRAP);
        recyclerView.setLayoutManager(layoutManager);

        return recyclerView;
    }

    private void handleNotExistedItemEntered(AutoCompleteTextView autoCompleteTextView) {
        autoCompleteTextView.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                String enteredText = v.getText().toString().trim();
                if (!Arrays.asList(suggestions).contains(enteredText)) {
                    redToast("Invalid symptom entered. Please try again or select a symptom from the list.");
                }
                v.setText("");
                return true;
            }
            return false;
        });
    }

    private void handleChooseItem(AutoCompleteTextView autoCompleteTextView,
                                  ArrayAdapter<String> adapter,
                                  List<String> chosenItems,
                                  ChosenItemsAdapter chosenItemsAdapter) {
        autoCompleteTextView.setOnItemClickListener((parent, view, position, id) -> {
            String chosenItem = adapter.getItem(position);

            if (chosenItems.contains(chosenItem)) {
                redToast("Symptom has already been added.");
                autoCompleteTextView.setText("");
            } else {
                chosenItems.add(chosenItem);
                symptomsRequest.add(chosenItem);
                chosenItemsAdapter.notifyItemInserted(chosenItems.size() - 1);
                autoCompleteTextView.setText("");
                findViewById(R.id.clearAllButton).setVisibility(View.VISIBLE);
            }
        });
    }

    private void handleDeleteChosenItem(List<String> chosenItems, ChosenItemsAdapter chosenItemsAdapter) {
        chosenItemsAdapter.setOnCloseClickListener(pos -> {
            String item = chosenItems.get(pos);
            symptomsRequest.remove(item);
            chosenItems.remove(pos);
            chosenItemsAdapter.notifyItemRemoved(pos);
            chosenItemsAdapter.notifyItemRangeChanged(pos, chosenItems.size() - pos);
        });
    }

    private void predictAndDisplay() {
        Button predictButton = findViewById(R.id.predict_button);

        predictButton.setOnClickListener(v -> {
            if (symptomsRequest.isEmpty()) {
                redToast("Please specify your symptoms.");
                return;
            }
            OkHttpClient client = new OkHttpClient();
            HttpUrl.Builder urlBuilder = HttpUrl.parse(PREDICT_DISEASE_API_URL).newBuilder();
            for (String symptom : symptomsRequest) {
                urlBuilder.addQueryParameter("symptom", symptom);
            }

            Request request = new Request.Builder().url(urlBuilder.build().toString()).build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    new Handler(Looper.getMainLooper()).post(() -> redToast("Oops, something went wrong. Please try again."));
                    e.printStackTrace();
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (response.isSuccessful()) {
                        String responseData = response.body().string();

                        // display predicted disease
                        Intent intent = new Intent(MainActivity.this, DisplayResponseActivity.class);
                        intent.putExtra("response_data", responseData);
                        startActivity(intent);
                    }
                }
            });
        });
    }

    private void redToast(String message) {
        LayoutInflater inflater = getLayoutInflater();
        View layout = inflater.inflate(R.layout.red_toast, findViewById(R.id.red_toast_container));

        TextView text = layout.findViewById(R.id.toast_text);
        text.setText(message);

        Toast toast = new Toast(getApplicationContext());
        toast.setDuration(Toast.LENGTH_SHORT);
        toast.setView(layout);
        toast.setGravity(Gravity.CENTER, 0, 100);
        toast.show();
    }


    String[] suggestions = {
            "continuous sneezing",
            "pain in anal area",
            "pain behind eyes",
            "pain during bowel movement",
            "chest pain",
            "abdominal pain",
            "knee pain",
            "hip joint pain",
            "muscle pain",
            "back pain",
            "joint pain",
            "hip joint pain",
            "neck pain",
            "stomach pain",
            "vomiting",
            "painful walking",
            "history of alcohol consumption",
            "gas discharge",
            "yellow crust discharge",
            "tongue ulcers",
            "muscle wasting",
            "high fever",
            "prominent veins on calves",
            "lack of concentration",
            "passing gas",
            "internal itching",
            "fatigue",
            "loss of appetite",
            "weight loss",
            "loss of smell",
            "loss of balance",
            "acne",
            "nodular skin eruptions",
            "pus-filled pimples",
            "headache",
            "acute liver failure",
            "depression",
            "bladder discomfort",
            "discolored spots",
            "diarrhea",
            "irritability",
            "yellow urine",
            "yellow eyes",
            "yellowish skin",
            "shortness of breath",
            "congestion",
            "anxiety",
            "nail inflammation",
            "sunken eyes",
            "dizziness",
            "constipation",
            "blurred or distorted vision",
            "weight gain",
            "swollen lymph nodes",
            "enlarged thyroid",
            "bloating",
            "sensory changes",
            "changes in sensitivity",
            "dehydration",
            "rust-colored sputum",
            "cough",
            "acidity",
            "coma",
            "blood in stool",
            "blood in sputum",
            "bloody discharge",
            "bloody urination",
            "brittle nails",
            "mild fever",
            "skin peeling",
            "muscle weakness",
            "lethargy",
            "sputum",
            "phlegm",
            "joint swelling",
            "limb swelling",
            "vascular swelling",
            "swollen legs",
            "swollen blood vessels",
            "excessive hunger",
            "small nail dents",
            "slurred speech",
            "runny nose",
            "malaise",
            "abnormal menstruation",
            "unpleasant urine odor",
            "irregular blood sugar levels",
            "restlessness",
            "instability",
            "non-sterile injections",
            "unsteadiness",
            "nausea",
            "rotational movements",
            "puffy face and eyes",
            "obesity",
            "chills",
            "swollen legs",
            "fluid overload",
            "blood transfusion",
            "mood swings",
            "burning during urination",
            "urinary burning",
            "increased acidity",
            "increased appetite",
            "sweating",
            "throat spots",
            "throat irritation",
            "anal irritation",
            "yellowing of eyes",
            "extramarital contacts",
            "polyuria",
            "diaper rash",
            "sensory impairment",
            "constant urge to urinate",
            "constant sneezing",
            "eye redness",
            "rapid heartbeat",
            "blisters",
            "neck stiffness",
            "distended blood vessels",
            "digestive disorders",
            "visual disturbances",
            "blurred or distorted vision",
            "scars",
            "itching",
            "palpitations",
            "sinus pressure",
            "bruises",
            "family history",
            "stiffness of movement",
            "weakness on one side of the body",
            "limb weakness",
            "mucous sputum",
            "tearing",
            "yellow crust oozing",
            "silvery coating",
            "seizures",
            "dryness and tingling of lips",
            "dark urine",
            "pressure in nasal sinuses",
            "sinus pressure",
            "toxic appearance (typhoid)",
            "toxic appearance (enteric typhoid)",
            "trembling",
            "cold hands and feet",
            "red sore around nose",
            "red spots on body",
            "blackheads",
            "skin rash",
            "stomach bleeding"
    };
}