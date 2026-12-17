package com.example.agroalerta.ui.theme

import com.example.agroalerta.R
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Green = Color(0xFF1B4D3E)
private val GreenSoft = Color(0xFFE4ECE6)
private val Bg = Color(0xFFF4F6F1)
private val TextDark = Color(0xFF1F2A24)
private val Muted = Color(0xFF6B766F)
private val BorderColor = Color(0xFFDDE3DD)

@Composable
fun LoginScreen(
    errorMessage: String? = null,
    onLogin: (email: String, password: String) -> Unit = { _, _ -> },
    onCreateAccount: () -> Unit = {}
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
    ) {
        // Encabezado
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Green),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Spa, contentDescription = null, tint = Color.White)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text("AgroAlerta", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = Green)
            }
        }

        // Imagen principal
        Box(modifier = Modifier.fillMaxWidth().height(180.dp)) {
            Image(
                painter = painterResource(R.drawable.campo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color(0x99102A1E)))
                )
            )
            Text(
                "Cerca del campo\nA tiempo para actuar.",
                color = Color.White,
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)
            )
        }

        // Formulario
        Column(Modifier.padding(horizontal = 16.dp, vertical = 24.dp)) {
            Text("Bienvenido a AgroAlerta", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Green)
            Spacer(Modifier.height(6.dp))
            Text(
                "Ingresa con tu cuenta de trabajo para revisar sus alertas y el predio.",
                fontSize = 14.sp, lineHeight = 20.sp, color = Muted
            )
            Spacer(Modifier.height(20.dp))

            FieldLabel("Correo")
            AppTextField(
                value = email,
                onValueChange = { email = it },
                placeholder = "Ingresa tu correo",
                keyboardType = KeyboardType.Email,
                trailing = { Icon(Icons.Outlined.Email, null, tint = Muted) }
            )

            Spacer(Modifier.height(18.dp))

            FieldLabel("Contraseña")
            AppTextField(
                value = password,
                onValueChange = { password = it },
                placeholder = "Ingresa tu contraseña",
                keyboardType = KeyboardType.Password,
                visualTransformation = if (showPassword) VisualTransformation.None
                else PasswordVisualTransformation(),
                trailing = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            if (showPassword) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                            contentDescription = if (showPassword) "Ocultar contraseña" else "Mostrar contraseña",
                            tint = Muted
                        )
                    }
                }
            )

            Spacer(Modifier.height(12.dp))

            // Mensaje de error del login
            if (errorMessage != null) {
                Text(
                    errorMessage,
                    color = Color(0xFFB3261E),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = { onLogin(email, password) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Green)
            ) {
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Ingresar", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }


            OutlinedButton(
                onClick = onCreateAccount,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Green)
            ) {
                Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Crear cuenta", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(20.dp))
            Text(
                "CUENTAS DE DEMOSTRACIÓN",
                fontSize = 11.sp, color = Green, fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Admin: admin@frutis.cl / Admin123\nSupervisor: supervisor@frutis.cl / Supervisor123\nMantenimiento: mantencion@frutis.cl / Mantencion123\nGerencia: gerencia@frutis.cl / Gerencia123\nASTI: asti@frutis.cl / Asti123",
                fontSize = 10.sp, lineHeight = 16.sp, color = Muted,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .background(GreenSoft).padding(10.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Credenciales locales de prueba. Cámbialas antes de distribuir la app.",
                fontSize = 10.sp, color = Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun CreateAccountScreen(
    errorMessage: String? = null,
    onCreateAccount: (name: String, email: String, password: String) -> Unit = { _, _, _ -> },
    onBackToLogin: () -> Unit = {}
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().background(Bg).verticalScroll(rememberScrollState())
            .navigationBarsPadding().statusBarsPadding().padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Green), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Spa, contentDescription = null, tint = Color.White)
            }
            Spacer(Modifier.width(12.dp))
            Text("AgroAlerta", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = Green)
        }
        Spacer(Modifier.height(32.dp))
        Text("Crear cuenta", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Green)
        Spacer(Modifier.height(6.dp))
        Text("Registra tus datos para acceder a AgroAlerta.", fontSize = 14.sp, color = Muted)
        Spacer(Modifier.height(24.dp))

        FieldLabel("Nombre completo")
        AppTextField(name, { name = it }, "Ingresa tu nombre", KeyboardType.Text,
            trailing = { Icon(Icons.Outlined.Person, null, tint = Muted) })
        Spacer(Modifier.height(16.dp))
        FieldLabel("Correo")
        AppTextField(email, { email = it }, "nombre@correo.cl", KeyboardType.Email,
            trailing = { Icon(Icons.Outlined.Email, null, tint = Muted) })
        Spacer(Modifier.height(16.dp))
        FieldLabel("Contraseña (mínimo 6 caracteres)")
        AppTextField(password, { password = it }, "Crea una contraseña", KeyboardType.Password,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailing = { IconButton(onClick = { showPassword = !showPassword }) { Icon(if (showPassword) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff, "Mostrar u ocultar contraseña", tint = Muted) } })
        Spacer(Modifier.height(16.dp))
        FieldLabel("Confirmar contraseña")
        AppTextField(confirmPassword, { confirmPassword = it }, "Repite tu contraseña", KeyboardType.Password,
            visualTransformation = PasswordVisualTransformation(),
            trailing = { Icon(Icons.Outlined.Lock, null, tint = Muted) })
        Spacer(Modifier.height(12.dp))
        val visibleError = errorMessage ?: formError
        if (visibleError != null) {
            Text(visibleError, color = Color(0xFFB3261E), fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                formError = when {
                    name.isBlank() || email.isBlank() || password.isBlank() || confirmPassword.isBlank() -> "Completa todos los campos."
                    !email.contains("@") || !email.substringAfter("@", "").contains(".") -> "Ingresa un correo válido."
                    password.length < 6 -> "La contraseña debe tener al menos 6 caracteres."
                    password != confirmPassword -> "Las contraseñas no coinciden."
                    else -> null
                }
                if (formError == null) onCreateAccount(name.trim(), email.trim(), password)
            },
            modifier = Modifier.fillMaxWidth().height(52.dp), shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = Green)
        ) {
            Icon(Icons.Outlined.PersonAdd, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Crear cuenta", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(8.dp))
        Text("Las cuentas se guardan en el servidor (MySQL) con la contraseña cifrada.", fontSize = 12.sp, color = Muted)
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onBackToLogin, modifier = Modifier.fillMaxWidth()) {
            Text("Ya tengo una cuenta · Volver al inicio de sesión", color = Green)
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: @Composable () -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = TextDark, fontSize = 14.sp) },
        singleLine = true,
        visualTransformation = visualTransformation,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        trailingIcon = trailing,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedBorderColor = Green,
            unfocusedBorderColor = BorderColor,
            cursorColor = Green
        ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
    )
}