package com.example.agroalerta

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.example.agroalerta.ui.AgroViewModel
import com.example.agroalerta.ui.theme.CreateAccountScreen
import com.example.agroalerta.ui.theme.InicioMenuScreen
import com.example.agroalerta.ui.theme.LoginScreen

class MainActivity : ComponentActivity() {

    private val vm: AgroViewModel by viewModels()

    private val permisoNotificaciones =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            MaterialTheme {
                var showingCreateAccount by remember { mutableStateOf(false) }
                var errorCrear by remember { mutableStateOf<String?>(null) }

                when {
                    vm.session != null -> InicioMenuScreen(vm = vm, onLogout = { vm.cerrarSesion() })

                    showingCreateAccount -> Box(Modifier.fillMaxSize()) {
                        CreateAccountScreen(
                            errorMessage = errorCrear,
                            onBackToLogin = { showingCreateAccount = false; errorCrear = null },
                            onCreateAccount = { name, email, password ->
                                vm.registrar(name, email, password) { err ->
                                    if (err == null) {
                                        Toast.makeText(this@MainActivity, "Cuenta creada. Ya puedes iniciar sesión.", Toast.LENGTH_LONG).show()
                                        showingCreateAccount = false
                                        errorCrear = null
                                    } else errorCrear = err
                                }
                            }
                        )
                        if (vm.cargando) CircularProgressIndicator(Modifier.align(Alignment.Center))
                    }

                    else -> Box(Modifier.fillMaxSize()) {
                        LoginScreen(
                            errorMessage = vm.error,
                            onCreateAccount = { showingCreateAccount = true; vm.error = null },
                            onLogin = { email, password ->
                                if (email.isBlank() || password.isBlank()) vm.error = "Completa tu correo y contraseña"
                                else vm.login(email, password)
                            }
                        )
                        if (vm.cargando) CircularProgressIndicator(Modifier.align(Alignment.Center))
                    }
                }
            }
        }
    }
}