name: APK
on: [push, workflow_dispatch]

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'
      - uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.9'

      - name: Proje dosyalarini olustur
        run: |
          mkdir -p app/src/main/java/com/tv/eq

          cat > settings.gradle <<'EOF'
          pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
          dependencyResolutionManagement { repositories { google(); mavenCentral() } }
          rootProject.name = 'tveq'
          include ':app'
          EOF

          cat > app/build.gradle <<'EOF'
          plugins { id 'com.android.application' version '8.7.3' }
          android {
              namespace 'com.tv.eq'
              compileSdk 34
              defaultConfig {
                  applicationId 'com.tv.eq'
                  minSdk 23
                  targetSdk 34
                  versionCode 1
                  versionName '0.1'
              }
          }
          EOF

          cat > app/src/main/AndroidManifest.xml <<'EOF'
          <manifest xmlns:android="http://schemas.android.com/apk/res/android">
              <uses-permission android:name="android.permission.MODIFY_AUDIO_SETTINGS"/>
              <uses-feature android:name="android.software.leanback" android:required="false"/>
              <uses-feature android:name="android.hardware.touchscreen" android:required="false"/>
              <application android:label="TV Ekolayzir">
                  <activity android:name=".MainActivity" android:exported="true">
                      <intent-filter>
                          <action android:name="android.intent.action.MAIN"/>
                          <category android:name="android.intent.category.LAUNCHER"/>
                          <category android:name="android.intent.category.LEANBACK_LAUNCHER"/>
                      </intent-filter>
                  </activity>
              </application>
          </manifest>
          EOF

          cat > app/src/main/java/com/tv/eq/MainActivity.java <<'EOF'
          package com.tv.eq;

          import android.app.Activity;
          import android.media.audiofx.Equalizer;
          import android.os.Bundle;
          import android.widget.*;

          public class MainActivity extends Activity {
              static Equalizer eq;

              @Override
              protected void onCreate(Bundle b) {
                  super.onCreate(b);
                  LinearLayout root = new LinearLayout(this);
                  root.setOrientation(LinearLayout.VERTICAL);
                  root.setPadding(60, 40, 60, 40);
                  ScrollView scroll = new ScrollView(this);
                  scroll.addView(root);
                  setContentView(scroll);

                  try {
                      if (eq == null) {
                          eq = new Equalizer(0, 0);
                          eq.setEnabled(true);
                      }
                  } catch (Exception e) {
                      text(root, "Bu TV genel ekolayzire izin vermiyor: " + e.getMessage());
                      return;
                  }

                  final Button power = new Button(this);
                  power.setText(eq.getEnabled() ? "ACIK" : "KAPALI");
                  power.setOnClickListener(v -> {
                      eq.setEnabled(!eq.getEnabled());
                      power.setText(eq.getEnabled() ? "ACIK" : "KAPALI");
                  });
                  root.addView(power);

                  final short[] range = eq.getBandLevelRange();
                  for (short i = 0; i < eq.getNumberOfBands(); i++) {
                      final short band = i;
                      LinearLayout row = new LinearLayout(this);
                      final TextView label = text(row, "");
                      label.setWidth(500);
                      show(label, band);
                      for (final int step : new int[]{-200, 200}) {
                          Button btn = new Button(this);
                          btn.setText(step < 0 ? "-" : "+");
                          btn.setOnClickListener(v -> {
                              int level = eq.getBandLevel(band) + step;
                              level = Math.max(range[0], Math.min(range[1], level));
                              eq.setBandLevel(band, (short) level);
                              show(label, band);
                          });
                          row.addView(btn);
                      }
                      root.addView(row);
                  }
              }

              void show(TextView t, short band) {
                  t.setText(eq.getCenterFreq(band) / 1000 + " Hz : " + eq.getBandLevel(band) / 100 + " dB");
              }

              TextView text(LinearLayout parent, String s) {
                  TextView t = new TextView(this);
                  t.setText(s);
                  t.setTextSize(22);
                  parent.addView(t);
                  return t;
              }
          }
          EOF

      - name: APK derle
        run: gradle :app:assembleDebug

      - uses: actions/upload-artifact@v4
        with:
          name: tv-ekolayzir-apk
          path: app/build/outputs/apk/debug/app-debug.apk
