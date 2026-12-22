package com.tv.eq;

import android.app.Activity;
import android.media.audiofx.Equalizer;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private Equalizer equalizer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(60, 40, 60, 40);

        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(root);
        setContentView(scrollView);

        try {
            equalizer = new Equalizer(0, 0);
            equalizer.setEnabled(true);
        } catch (Exception exception) {
            addText(root, "Bu TV sistem ekolayzırına erişim vermiyor.");
            addText(root, exception.getMessage());
            return;
        }

        TextView status = addText(root, equalizer.getEnabled() ? "Ekolayzır açık" : "Ekolayzır kapalı");
        status.setTextSize(24);

        Button power = new Button(this);
        power.setText("Aç / Kapat");
        power.setOnClickListener(view -> {
            boolean enabled = equalizer.getEnabled();
            equalizer.setEnabled(!enabled);
            status.setText(equalizer.getEnabled() ? "Ekolayzır açık" : "Ekolayzır kapalı");
        });
        root.addView(power);

        short[] levelRange = equalizer.getBandLevelRange();
        for (short band = 0; band < equalizer.getNumberOfBands(); band++) {
            final short currentBand = band;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 16, 0, 16);

            TextView label = addText(row, "");
            label.setWidth(650);
            updateLabel(label, currentBand);

            Button decrease = createLevelButton("-");
            decrease.setOnClickListener(view ->
                    changeBandLevel(currentBand, levelRange, -100, label));

            Button increase = createLevelButton("+");
            increase.setOnClickListener(view ->
                    changeBandLevel(currentBand, levelRange, 100, label));

            row.addView(decrease);
            row.addView(increase);
            root.addView(row);
        }
    }

    private void changeBandLevel(short band, short[] range, int delta, TextView label) {
        int level = equalizer.getBandLevel(band) + delta;
        level = Math.max(range[0], Math.min(range[1], level));
        equalizer.setBandLevel(band, (short) level);
        updateLabel(label, band);
    }

    private void updateLabel(TextView label, short band) {
        int frequency = equalizer.getCenterFreq(band) / 1000;
        int level = equalizer.getBandLevel(band) / 100;
        label.setText(frequency + " Hz : " + (level >= 0 ? "+" : "") + level + " dB");
    }

    private TextView addText(LinearLayout parent, String text) {
        TextView textView = new TextView(this);
        textView.setText(text);
        textView.setTextSize(22);
        parent.addView(textView);
        return textView;
    }

    private Button createLevelButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextSize(22);
        button.setMinWidth(140);
        return button;
    }

    @Override
    protected void onPause() {
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (equalizer != null) {
            equalizer.release();
            equalizer = null;
        }
        super.onDestroy();
    }
}
