package com.xtorch;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Context;
import android.graphics.Color;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraManager;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.RelativeLayout;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import com.google.android.gms.ads.LoadAdError;

public class MainActivity extends AppCompatActivity {

    Button torchBtn, strobeBtn, sosBtn, screenLightBtn;
    SeekBar strobeSpeed;
    TextView modeLabel;
    boolean isTorchOn = false;
    CameraManager cameraManager;
    String cameraId;
    Handler handler = new Handler();
    int strobeDelay = 500;
    boolean isStrobeOn = false;
    boolean isSosOn = false;

    RelativeLayout screenLightLayout;

    AdView bannerAd;
    InterstitialAd interstitialAd;
    int actionCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        torchBtn = findViewById(R.id.torchBtn);
        strobeBtn = findViewById(R.id.strobeBtn);
        sosBtn = findViewById(R.id.sosBtn);
        screenLightBtn = findViewById(R.id.screenLightBtn);
        strobeSpeed = findViewById(R.id.strobeSpeed);
        modeLabel = findViewById(R.id.modeLabel);
        screenLightLayout = findViewById(R.id.screenLightLayout);
        bannerAd = findViewById(R.id.bannerAd);

        MobileAds.initialize(this, initializationStatus -> {
            // Optional callback
        });

        // Load Ads
        AdRequest adRequest = new AdRequest.Builder().build();
        bannerAd.loadAd(adRequest);
        loadInterstitial();

        // Torch setup
        cameraManager = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
        try {
            cameraId = cameraManager.getCameraIdList()[0];
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }

        torchBtn.setOnClickListener(v -> {
            toggleTorch();
            showInterstitialEveryFewActions();
        });

        strobeBtn.setOnClickListener(v -> {
            toggleStrobe();
            showInterstitialEveryFewActions();
        });

        sosBtn.setOnClickListener(v -> {
            toggleSos();
            showInterstitialEveryFewActions();
        });

        screenLightBtn.setOnClickListener(v -> {
            toggleScreenLight();
            showInterstitialEveryFewActions();
        });

        strobeSpeed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                strobeDelay = Math.max(100, progress * 10); // Minimum 100ms
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private void toggleTorch() {
        try {
            if (isTorchOn) {
                cameraManager.setTorchMode(cameraId, false);
                torchBtn.setText("Torch ON");
                isTorchOn = false;
            } else {
                cameraManager.setTorchMode(cameraId, true);
                torchBtn.setText("Torch OFF");
                isTorchOn = true;
            }
        } catch (CameraAccessException e) {
            Toast.makeText(this, "Torch not available", Toast.LENGTH_SHORT).show();
        }
    }

    private void toggleStrobe() {
        if (isStrobeOn) {
            handler.removeCallbacksAndMessages(null);
            try {
                cameraManager.setTorchMode(cameraId, false);
            } catch (Exception ignored) {}
            strobeBtn.setText("Strobe Mode");
            isStrobeOn = false;
        } else {
            isStrobeOn = true;
            strobeBtn.setText("Stop Strobe");
            handler.post(strobeRunnable);
        }
    }

    private final Runnable strobeRunnable = new Runnable() {
        boolean light = false;
        @Override
        public void run() {
            try {
                cameraManager.setTorchMode(cameraId, light);
                light = !light;
                handler.postDelayed(this, strobeDelay);
            } catch (Exception ignored) {}
        }
    };

    private void toggleSos() {
        if (isSosOn) {
            handler.removeCallbacksAndMessages(null);
            try {
                cameraManager.setTorchMode(cameraId, false);
            } catch (Exception ignored) {}
            sosBtn.setText("SOS Mode");
            isSosOn = false;
        } else {
            isSosOn = true;
            sosBtn.setText("Stop SOS");
            handler.post(sosRunnable);
        }
    }

    private final Runnable sosRunnable = new Runnable() {
        int index = 0;
        String sosPattern = "...---..."; // Morse SOS
        @Override
        public void run() {
            if (!isSosOn) return;
            try {
                if (sosPattern.charAt(index) == '-') {
                    cameraManager.setTorchMode(cameraId, true);
                    handler.postDelayed(() -> {
                        try { cameraManager.setTorchMode(cameraId, false); } catch (Exception ignored) {}
                    }, 600);
                } else if (sosPattern.charAt(index) == '.') {
                    cameraManager.setTorchMode(cameraId, true);
                    handler.postDelayed(() -> {
                        try { cameraManager.setTorchMode(cameraId, false); } catch (Exception ignored) {}
                    }, 200);
                }
                index = (index + 1) % sosPattern.length();
                handler.postDelayed(this, 800);
            } catch (Exception ignored) {}
        }
    };

    private void toggleScreenLight() {
        if (screenLightLayout.getVisibility() == View.VISIBLE) {
            screenLightLayout.setVisibility(View.GONE);
            screenLightBtn.setText("Screen Light");
        } else {
            screenLightLayout.setVisibility(View.VISIBLE);
            screenLightLayout.setBackgroundColor(Color.YELLOW); // can expand to color picker
            screenLightBtn.setText("Close Screen Light");
        }
    }

    private void showInterstitialEveryFewActions() {
        actionCount++;
        if (actionCount % 4 == 0 && interstitialAd != null) {
            interstitialAd.show(this);
            loadInterstitial();
        }
    }

    private void loadInterstitial() {
        AdRequest adRequest = new AdRequest.Builder().build();
        InterstitialAd.load(this, "ca-app-pub-3940256099942544/1033173712", adRequest,
                new InterstitialAdLoadCallback() {
                    @Override
                    public void onAdLoaded(InterstitialAd ad) {
                        interstitialAd = ad;
                    }

                    @Override
                    public void onAdFailedToLoad(LoadAdError adError) {
                        interstitialAd = null;
                    }
                });
    }
}
