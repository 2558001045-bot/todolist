package com.example.todolist
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import kotlin.math.sqrt

class MainActivity : AppCompatActivity(), SensorEventListener {
    private lateinit var authRepository: AuthRepository
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var lastShakeTime = 0L
    private var shakeThreshold = 25f

    override fun onCreate(savedInstanceState: Bundle?) {
        LocalPreferences.applyTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        if (!LocalPreferences.email(this).isNullOrBlank() &&
            !LocalPreferences.userId(this).isNullOrBlank()
        ) {
            startActivity(Intent(this, TareasActivity::class.java))
            finish()
            return
        }

        val etCorreo = findViewById<TextInputEditText>(R.id.etCorreoLogin)
        val etPassword = findViewById<TextInputEditText>(R.id.etPasswordLogin)
        val btnIniciar = findViewById<Button>(R.id.btnIniciarSesion)
        val tvIrARegistro = findViewById<TextView>(R.id.tvIrARegistro)
        authRepository = AuthRepository()

        btnIniciar.setOnClickListener {
            val correo = etCorreo.text.toString().trim()
            val password = etPassword.text.toString()
            if (correo.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Ingresa tu correo y contraseña", Toast.LENGTH_SHORT).show()
            } else {
                btnIniciar.isEnabled = false
                authRepository.autenticar(correo, password.toCharArray()) { result ->
                    if (isFinishing || isDestroyed) return@autenticar
                    btnIniciar.isEnabled = true
                    result.onSuccess { user ->
                        LocalPreferences.saveSession(this, user.email, user.name, user.id)
                        startActivity(Intent(this, TareasActivity::class.java))
                    }.onFailure {
                        Toast.makeText(
                            this,
                            it.message ?: "No se pudo iniciar sesión. Si aún no tienes cuenta, regístrate.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }

        tvIrARegistro.setOnClickListener {
            startActivity(Intent(this, RegistroActivity::class.java))
        }
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(
            Sensor.TYPE_ACCELEROMETER
        )
    }

    override fun onResume() {
        super.onResume()
     accelerometer?.let {
         sensorManager.registerListener(this,it, SensorManager.SENSOR_DELAY_UI)
     }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            val x = it.values[0]
            val y = it.values[1]
            val z = it.values[2]

            val acceleration = sqrt(x*x+y*y+z*z)
            val currentTime = System.currentTimeMillis()
            if(
                acceleration > shakeThreshold &&
                currentTime - lastShakeTime > 1000
            ){
                lastShakeTime = currentTime
                showShakeConfirmation()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {

    }
    private fun showShakeConfirmation(){
        AlertDialog.Builder(this)
            .setTitle("Movimiento detectado")
            .setMessage("Deseas completar la tarea seleccionada?")
            .setPositiveButton("Completar"){_,_->
                //Actualizar la tarea en Room

            }
            .setNegativeButton("Cancelar",null)
            .show()
    }

    override fun onDestroy() {
        if (::authRepository.isInitialized) authRepository.close()
        super.onDestroy()
    }
}
