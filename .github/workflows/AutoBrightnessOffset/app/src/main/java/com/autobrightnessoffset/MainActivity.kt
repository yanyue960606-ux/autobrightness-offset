package com.autobrightnessoffset

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private lateinit var lightSensor: Sensor
    private lateinit var lightSensorTextView: TextView
    private lateinit var offsetTextView: TextView
    private lateinit var serviceStatusTextView: TextView
    private lateinit var serviceToggleButton: Button
    private lateinit var brightnessSeekBar: SeekBar

    private var currentLightValue = 0f
    private var currentOffset = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initViews()
        initSensor()
        setupSeekBar()
        updateServiceStatus()

        serviceToggleButton.setOnClickListener {
            toggleService()
        }
    }

    private fun initViews() {
        lightSensorTextView = findViewById(R.id.lightSensorTextView)
        offsetTextView = findViewById(R.id.offsetTextView)
        serviceStatusTextView = findViewById(R.id.serviceStatusTextView)
        serviceToggleButton = findViewById(R.id.serviceToggleButton)
        brightnessSeekBar = findViewById(R.id.brightnessSeekBar)
    }

    private fun initSensor() {
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

        if (lightSensor == null) {
            Toast.makeText(this, "设备不支持光传感器", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun setupSeekBar() {
        brightnessSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                currentOffset = progress - 50
                updateOffsetDisplay()

                if (isServiceRunning()) {
                    val intent = Intent(this@MainActivity, BrightnessService::class.java)
                    intent.action = BrightnessService.ACTION_UPDATE_OFFSET
                    intent.putExtra("offset", currentOffset)
                    startService(intent)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
    }

    private fun updateOffsetDisplay() {
        val sign = if (currentOffset >= 0) "+" else ""
        offsetTextView.text = "亮度偏移: $sign$currentOffset"
    }

    private fun toggleService() {
        if (isServiceRunning()) {
            stopService(Intent(this, BrightnessService::class.java))
            serviceToggleButton.text = "启动服务"
            Toast.makeText(this, "亮度调节服务已停止", Toast.LENGTH_SHORT).show()
        } else {
            val intent = Intent(this, BrightnessService::class.java)
            intent.putExtra("offset", currentOffset)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }

            serviceToggleButton.text = "停止服务"
            Toast.makeText(this, "亮度调节服务已启动", Toast.LENGTH_SHORT).show()
        }
        updateServiceStatus()
    }

    private fun isServiceRunning(): Boolean {
        return BrightnessService.isRunning
    }

    private fun updateServiceStatus() {
        val status = if (isServiceRunning()) "运行中" else "未运行"
        serviceStatusTextView.text = "服务状态: $status"
        serviceToggleButton.text = if (isServiceRunning()) "停止服务" else "启动服务"
    }

    override fun onResume() {
        super.onResume()
        sensorManager.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_NORMAL)
        updateServiceStatus()
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_LIGHT) {
            currentLightValue = event.values[0]
            lightSensorTextView.text = "环境光强度: ${String.format("%.1f", currentLightValue)}"
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
    }
}