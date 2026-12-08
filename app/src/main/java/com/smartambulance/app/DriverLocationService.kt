package com.smartambulance.app

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class DriverLocationService : Service() {

    companion object {

        private const val TAG =
            "DRIVER_SERVICE"

        private const val ALERT_TAG =
            "DRIVER_ALERT"

        private const val SERVICE_CHANNEL_ID =
            "driver_location_service_v2"

        private const val SERVICE_NOTIFICATION_ID =
            2001

        private const val ALERT_COOLDOWN_MS =
            30_000L
    }

    private var vehicleId =
        "UNKNOWN"

    private var lastAlertTime =
        0L

    private lateinit var fusedLocationClient:
            FusedLocationProviderClient

    /**
     * GPS callback
     */
    private val locationCallback =
        object : LocationCallback() {

            override fun onLocationResult(
                result: LocationResult
            ) {

                val location =
                    result.lastLocation

                if (location == null) {

                    Log.w(
                        TAG,
                        "GPS returned null location"
                    )

                    return
                }

                val latitude =
                    location.latitude

                val longitude =
                    location.longitude

                val speedKmh =
                    location.speed.toDouble() * 3.6

                val heading =
                    if (location.hasBearing()) {
                        location.bearing.toDouble()
                    } else {
                        0.0
                    }

                Log.d(
                    TAG,
                    "GPS: vehicle=$vehicleId " +
                            "lat=$latitude " +
                            "lon=$longitude " +
                            "speed=${speedKmh}km/h " +
                            "heading=$heading"
                )

                if (vehicleId == "UNKNOWN") {

                    Log.e(
                        TAG,
                        "Vehicle ID is UNKNOWN"
                    )

                    return
                }

                val vehicleData =
                    VehicleLocationRequest(
                        vehicle_id = vehicleId,
                        latitude = latitude,
                        longitude = longitude,
                        speed = speedKmh,
                        heading = heading
                    )

                Log.d(
                    TAG,
                    "Sending vehicle check to FastAPI..."
                )

                RetrofitClient.api
                    .checkVehicle(vehicleData)
                    .enqueue(
                        object :
                            Callback<VehicleCheckResponse> {

                            override fun onResponse(
                                call: Call<VehicleCheckResponse>,
                                response: Response<VehicleCheckResponse>
                            ) {

                                Log.d(
                                    TAG,
                                    "FastAPI HTTP status = ${response.code()}"
                                )

                                if (!response.isSuccessful) {

                                    Log.e(
                                        TAG,
                                        "❌ FastAPI returned HTTP ${response.code()}"
                                    )

                                    return
                                }

                                val data = response.body()

                                if (data == null) {

                                    Log.e(
                                        TAG,
                                        "❌ FastAPI response body is NULL"
                                    )

                                    return
                                }

                                Log.d(
                                    ALERT_TAG,
                                    "FastAPI RESPONSE → " +
                                            "alert=${data.alert}, " +
                                            "distance=${data.distance}, " +
                                            "sameDirection=${data.same_direction}"
                                )

                                if (data.alert) {

                                    Log.w(
                                        ALERT_TAG,
                                        "🚨🚨 AMBULANCE ALERT = TRUE 🚨🚨"
                                    )

                                    showAlertWithCooldown()

                                } else {

                                    Log.d(
                                        ALERT_TAG,
                                        "No emergency alert"
                                    )
                                }
                            }

                            override fun onFailure(
                                call:
                                Call<VehicleCheckResponse>,
                                t: Throwable
                            ) {

                                Log.e(
                                    TAG,
                                    "❌ FastAPI connection failed",
                                    t
                                )

                                Log.e(
                                    TAG,
                                    "Error: ${t.message}"
                                )
                            }
                        }
                    )
            }
        }

    override fun onCreate() {

        super.onCreate()

        Log.d(
            TAG,
            "DriverLocationService created"
        )

        fusedLocationClient =
            LocationServices
                .getFusedLocationProviderClient(this)

        createServiceNotificationChannel()

        startForeground(
            SERVICE_NOTIFICATION_ID,
            createServiceNotification()
        )
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        val receivedVehicleId =
            intent
                ?.getStringExtra("VEHICLE_ID")
                ?.trim()

        if (
            !receivedVehicleId.isNullOrEmpty()
        ) {

            vehicleId =
                receivedVehicleId

            Log.d(
                TAG,
                "Vehicle ID received: $vehicleId"
            )

            getSharedPreferences(
                "SmartAmbulancePrefs",
                MODE_PRIVATE
            )
                .edit()
                .putString(
                    "vehicleId",
                    vehicleId
                )
                .apply()

        } else {

            vehicleId =
                getSharedPreferences(
                    "SmartAmbulancePrefs",
                    MODE_PRIVATE
                )
                    .getString(
                        "vehicleId",
                        "UNKNOWN"
                    )
                    ?: "UNKNOWN"

            Log.d(
                TAG,
                "Recovered vehicle ID: $vehicleId"
            )
        }

        updateServiceNotification()

        startDriverLocation()

        return START_STICKY
    }

    /**
     * Start GPS monitoring.
     */
    private fun startDriverLocation() {

        if (
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {

            Log.e(
                TAG,
                "❌ Location permission not granted"
            )

            stopSelf()

            return
        }

        Log.d(
            TAG,
            "Starting GPS monitoring..."
        )

        val request =
            LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY,
                5000L
            )
                .setMinUpdateIntervalMillis(
                    3000L
                )
                .setWaitForAccurateLocation(
                    false
                )
                .build()

        fusedLocationClient
            .requestLocationUpdates(
                request,
                locationCallback,
                mainLooper
            )
            .addOnSuccessListener {

                Log.d(
                    TAG,
                    "✅ GPS location updates started"
                )
            }
            .addOnFailureListener { error ->

                Log.e(
                    TAG,
                    "❌ Failed to start GPS",
                    error
                )
            }
    }

    /**
     * Prevent notification every 5 seconds.
     */
    private fun showAlertWithCooldown() {

        val currentTime =
            System.currentTimeMillis()

        if (
            currentTime - lastAlertTime <
            ALERT_COOLDOWN_MS
        ) {

            Log.d(
                ALERT_TAG,
                "Alert suppressed by 30-second cooldown"
            )

            return
        }

        lastAlertTime =
            currentTime

        Log.w(
            ALERT_TAG,
            "🔔 Calling NotificationHelper..."
        )

        NotificationHelper
            .showAmbulanceAlert(this)
    }

    /**
     * Create foreground service channel.
     */
    private fun createServiceNotificationChannel() {

        if (
            Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.O
        ) {

            val channel =
                NotificationChannel(
                    SERVICE_CHANNEL_ID,
                    "Driver Location Service",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {

                    description =
                        "Keeps emergency vehicle monitoring active"
                }

            val manager =
                getSystemService(
                    NotificationManager::class.java
                )

            manager.createNotificationChannel(
                channel
            )
        }
    }

    /**
     * Foreground service notification.
     */
    private fun createServiceNotification():
            Notification {

        return NotificationCompat
            .Builder(
                this,
                SERVICE_CHANNEL_ID
            )
            .setContentTitle(
                "🚗 Vehicle Monitoring Active"
            )
            .setContentText(
                "Vehicle $vehicleId is monitoring for emergency ambulances"
            )
            .setSmallIcon(
                android.R.drawable.ic_menu_mylocation
            )
            .setOngoing(true)
            .setCategory(
                NotificationCompat.CATEGORY_SERVICE
            )
            .build()
    }

    /**
     * Update foreground notification.
     */
    private fun updateServiceNotification() {

        val manager =
            getSystemService(
                NotificationManager::class.java
            )

        manager.notify(
            SERVICE_NOTIFICATION_ID,
            createServiceNotification()
        )

        Log.d(
            TAG,
            "Foreground notification updated for $vehicleId"
        )
    }

    override fun onDestroy() {

        Log.d(
            TAG,
            "DriverLocationService destroyed"
        )

        fusedLocationClient
            .removeLocationUpdates(
                locationCallback
            )

        super.onDestroy()
    }

    override fun onBind(
        intent: Intent?
    ): IBinder? {

        return null
    }
}