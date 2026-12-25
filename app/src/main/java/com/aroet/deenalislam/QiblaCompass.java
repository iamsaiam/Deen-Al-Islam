package com.aroet.deenalislam;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.GeomagneticField;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.Surface;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.airbnb.lottie.LottieAnimationView;
import com.airbnb.lottie.LottieProperty;
import com.airbnb.lottie.model.KeyPath;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.material.card.MaterialCardView;
import com.aroet.deenalislam.managers.AppLocationManager;

import java.util.List;
import java.util.Locale;

public class QiblaCompass extends AppCompatActivity implements SensorEventListener {

    private ImageView qiblaPointer;
    private View kaabaOrbit;
    private View compassGlow;
    private LottieAnimationView lottieCompass;
    private MaterialCardView statusCard;
    private TextView tvAlignmentStatus, tvBearingValue, tvDistanceValue, tvCurrentCity;
    private ImageView refreshAction;

    private SensorManager sensorManager;
    private Sensor rotationSensor, accelerometer, magnetometer;

    private float[] gravity = new float[3];
    private float[] geomagnetic = new float[3];
    private float currentAzimuth = 0f;
    private float qiblaBearing = 0f;
    private float declination = 0f;
    private boolean isAligned = false;

    private static final double KAABA_LAT = 21.4225;
    private static final double KAABA_LON = 39.8262;
    private final Location KAABA = new Location("kaaba");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_qibla_compass);

        KAABA.setLatitude(KAABA_LAT);
        KAABA.setLongitude(KAABA_LON);

        EdgeToEdgeHelper.apply(this, findViewById(R.id.main), findViewById(R.id.appBarLayout), true);

        initUI();
        setupToolbar();
        setupSensors();
        fetchLocation();
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        refreshAction = toolbar.findViewById(R.id.actionRefreshQibla);
        if (refreshAction != null) {
            refreshAction.setOnClickListener(v -> refreshLocation());
        }
    }

    private void refreshLocation() {
        if (refreshAction != null) {
            refreshAction.animate()
                    .rotationBy(360f)
                    .setDuration(650L)
                    .setInterpolator(new AccelerateDecelerateInterpolator())
                    .start();
        }
        if (tvCurrentCity != null) {
            tvCurrentCity.setText(R.string.qibla_detecting_location);
        }
        fetchLocation();
    }

    private void initUI() {
        qiblaPointer = findViewById(R.id.qibla_pointer);
        kaabaOrbit = findViewById(R.id.kaabaOrbit);
        compassGlow = findViewById(R.id.compassGlow);
        lottieCompass = findViewById(R.id.lottieCompass);
        statusCard = findViewById(R.id.statusCard);
        tvAlignmentStatus = findViewById(R.id.tvAlignmentStatus);
        tvBearingValue = findViewById(R.id.tvBearingValue);
        tvDistanceValue = findViewById(R.id.tvDistanceValue);
        tvCurrentCity = findViewById(R.id.tvCurrentCity);

        tvCurrentCity.setText(R.string.qibla_detecting_location);

        if (kaabaOrbit != null) {
            View compassContainer = findViewById(R.id.compassContainer);
            if (compassContainer != null) {
                compassContainer.post(() -> {
                    kaabaOrbit.setPivotX(compassContainer.getWidth() / 2f);
                    kaabaOrbit.setPivotY(compassContainer.getHeight() / 2f);
                });
            }
        }
        
        // Initial Pulse for dynamic feel
        startGlowAnimation(compassGlow);
    }

    private void startGlowAnimation(View view) {
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(view, "scaleX", 1f, 1.2f, 1f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(view, "scaleY", 1f, 1.2f, 1f);
        scaleX.setDuration(2000);
        scaleY.setDuration(2000);
        scaleX.setRepeatCount(ValueAnimator.INFINITE);
        scaleY.setRepeatCount(ValueAnimator.INFINITE);
        scaleX.start();
        scaleY.start();
    }

    private void setupSensors() {
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager == null) return;

        rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        if (rotationSensor == null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
            if (accelerometer == null || magnetometer == null) {
                Toast.makeText(this, R.string.qibla_sensor_unsupported, Toast.LENGTH_LONG).show();
                tvAlignmentStatus.setText("Compass Sensors Missing");
            }
        }
    }

    private void fetchLocation() {
        AppLocationManager locManager = AppLocationManager.getInstance(this);
        
        if (!locManager.hasLocationPermission()) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 101);
            return;
        }

        locManager.getActiveLocation(new AppLocationManager.LocationCallbackListener() {
            @Override
            public void onLocationObtained(double lat, double lon, String name) {
                Location loc = new Location("user");
                loc.setLatitude(lat);
                loc.setLongitude(lon);
                updateQiblaLogic(loc);
                if (name != null) tvCurrentCity.setText(name);
            }

            @Override
            public void onLocationFailed(String error) {
                if (!isFinishing() && !isDestroyed()) {
                    tvCurrentCity.setText("Location Required");
                    Toast.makeText(QiblaCompass.this, "Location required for Qibla accuracy", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void updateQiblaLogic(Location userLoc) {
        // Calculate Magnetic Declination
        GeomagneticField field = new GeomagneticField(
                (float) userLoc.getLatitude(),
                (float) userLoc.getLongitude(),
                (float) userLoc.getAltitude(),
                System.currentTimeMillis()
        );
        declination = field.getDeclination();

        qiblaBearing = userLoc.bearingTo(KAABA);
        if (qiblaBearing < 0) qiblaBearing += 360;

        float distanceKm = userLoc.distanceTo(KAABA) / 1000;

        tvBearingValue.setText(String.format(Locale.ENGLISH, "%.1f°", qiblaBearing));
        tvDistanceValue.setText(String.format(Locale.ENGLISH, "%,.0f KM", distanceKm));

        // Use AppLocationManager to save the location and name
        AppLocationManager.getInstance(this).saveLocation(userLoc.getLatitude(), userLoc.getLongitude(), false);

        new Thread(() -> {
            try {
                if (isFinishing() || isDestroyed()) return;
                Geocoder geocoder = new Geocoder(this, Locale.getDefault());
                List<Address> addresses = geocoder.getFromLocation(userLoc.getLatitude(), userLoc.getLongitude(), 1);
                if (addresses != null && !addresses.isEmpty()) {
                    Address addr = addresses.get(0);
                    String city = addr.getLocality();
                    if (city == null) city = addr.getSubAdminArea();
                    String country = addr.getCountryName();
                    String finalLocation = (city != null ? city : "Unknown") + ", " + country;
                    AppLocationManager.getInstance(this).saveLocationName(finalLocation);
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed()) {
                            tvCurrentCity.setText(finalLocation);
                        }
                    });
                }
            } catch (Exception ignored) {}
        }).start();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        float azimuth = 0;
        boolean hasAzimuth = false;

        if (event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
            float[] rotationMatrix = new float[9];
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values);
            
            // Remap coordinate system based on screen rotation
            float[] remappedRotationMatrix = new float[9];
            int worldX = SensorManager.AXIS_X;
            int worldY = SensorManager.AXIS_Y;
            
            int rotation = getWindowManager().getDefaultDisplay().getRotation();
            if (rotation == Surface.ROTATION_90) {
                worldX = SensorManager.AXIS_Y;
                worldY = SensorManager.AXIS_MINUS_X;
            } else if (rotation == Surface.ROTATION_180) {
                worldX = SensorManager.AXIS_MINUS_X;
                worldY = SensorManager.AXIS_MINUS_Y;
            } else if (rotation == Surface.ROTATION_270) {
                worldX = SensorManager.AXIS_MINUS_Y;
                worldY = SensorManager.AXIS_X;
            }
            
            SensorManager.remapCoordinateSystem(rotationMatrix, worldX, worldY, remappedRotationMatrix);
            
            float[] orientation = new float[3];
            SensorManager.getOrientation(remappedRotationMatrix, orientation);
            azimuth = (float) Math.toDegrees(orientation[0]);
            hasAzimuth = true;
        } else if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            System.arraycopy(event.values, 0, gravity, 0, event.values.length);
            hasAzimuth = calculateAzimuthFromFallback();
            azimuth = currentAzimuth; 
        } else if (event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            System.arraycopy(event.values, 0, geomagnetic, 0, event.values.length);
            hasAzimuth = calculateAzimuthFromFallback();
            azimuth = currentAzimuth;
        }

        if (hasAzimuth) {
            if (event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
                // Adjust azimuth with magnetic declination to get True North
                azimuth = (azimuth + declination + 360) % 360;

                // --- Jitter-Free Smooth Filter ---
                float diff = azimuth - currentAzimuth;
                if (diff > 180) diff -= 360;
                else if (diff < -180) diff += 360;
                currentAzimuth += 0.15f * diff;
            }

            // Pointer direction logic
            float pointerTarget = qiblaBearing - currentAzimuth;

            if (lottieCompass != null) {
                lottieCompass.setRotation(-currentAzimuth);
            }
            if (qiblaPointer != null) {
                qiblaPointer.setRotation(pointerTarget);
            }
            if (kaabaOrbit != null) {
                kaabaOrbit.setRotation(pointerTarget);
            }

            checkAlignment(pointerTarget);
        }
    }

    private boolean calculateAzimuthFromFallback() {
        if (gravity == null || geomagnetic == null) return false;
        float[] rotationMatrix = new float[9];
        float[] I = new float[9];
        boolean success = SensorManager.getRotationMatrix(rotationMatrix, I, gravity, geomagnetic);
        if (success) {
            float[] remappedRotationMatrix = new float[9];
            int worldX = SensorManager.AXIS_X;
            int worldY = SensorManager.AXIS_Y;
            
            int rotation = getWindowManager().getDefaultDisplay().getRotation();
            if (rotation == Surface.ROTATION_90) {
                worldX = SensorManager.AXIS_Y;
                worldY = SensorManager.AXIS_MINUS_X;
            } else if (rotation == Surface.ROTATION_180) {
                worldX = SensorManager.AXIS_MINUS_X;
                worldY = SensorManager.AXIS_MINUS_Y;
            } else if (rotation == Surface.ROTATION_270) {
                worldX = SensorManager.AXIS_MINUS_Y;
                worldY = SensorManager.AXIS_X;
            }
            
            SensorManager.remapCoordinateSystem(rotationMatrix, worldX, worldY, remappedRotationMatrix);
            
            float[] orientation = new float[3];
            SensorManager.getOrientation(remappedRotationMatrix, orientation);
            float azimuth = (float) Math.toDegrees(orientation[0]);
            azimuth = (azimuth + declination + 360) % 360;

            float diff = azimuth - currentAzimuth;
            if (diff > 180) diff -= 360;
            else if (diff < -180) diff += 360;
            currentAzimuth += 0.1f * diff; 
            return true;
        }
        return false;
    }

    private void checkAlignment(float rotation) {
        float diff = Math.abs(rotation % 360);
        if (diff > 180) diff = 360 - diff;

        if (diff < 3.0) {
            if (!isAligned) {
                if (compassGlow != null) {
                    compassGlow.setBackgroundResource(R.drawable.circle_glow_green);
                    compassGlow.animate().scaleX(1.4f).scaleY(1.4f).setDuration(300).start();
                }
                if (lottieCompass != null) {
                    lottieCompass.animate().scaleX(1.05f).scaleY(1.05f).setDuration(500).start();
                }
                
                statusCard.setStrokeColor(ContextCompat.getColor(this, android.R.color.holo_green_dark));
                statusCard.setStrokeWidth(4);
                
                tvAlignmentStatus.setText(R.string.qibla_aligned);
                tvAlignmentStatus.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark));
                qiblaPointer.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                isAligned = true;
            }
        } else {
            if (isAligned) {
                if (compassGlow != null) {
                    compassGlow.setBackgroundResource(R.drawable.circle_glow_white);
                    compassGlow.animate().scaleX(1.0f).scaleY(1.0f).setDuration(300).start();
                }
                if (lottieCompass != null) {
                    lottieCompass.animate().scaleX(1.0f).scaleY(1.0f).setDuration(500).start();
                }

                statusCard.setStrokeWidth(0);

                tvAlignmentStatus.setText(R.string.qibla_finding);
                tvAlignmentStatus.setTextColor(ContextCompat.getColor(this, android.R.color.darker_gray));
                isAligned = false;
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (rotationSensor != null) {
            sensorManager.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_UI);
        } else {
            if (accelerometer != null) sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
            if (magnetometer != null) sensorManager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_UI);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 101 && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) fetchLocation();
    }
}
