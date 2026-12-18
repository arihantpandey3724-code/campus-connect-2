package com.campusconnect.iiitg.ui.auth

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.campusconnect.iiitg.R
import com.campusconnect.iiitg.utils.showBiometricPrompt
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun AuthGate(onSuccess: () -> Unit, onLogout: () -> Unit) {
    val context = LocalContext.current as FragmentActivity
    var authError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.app_logo),
            contentDescription = "App Logo",
            modifier = Modifier.size(140.dp),
            contentScale = ContentScale.Fit
        )
        Spacer(Modifier.height(24.dp))
        Text("Session Locked", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Authenticate to access CampusConnect IIITG", textAlign = TextAlign.Center, color = Color.Gray)

        if (!authError.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(authError!!, color = Color.Red, fontSize = 12.sp, textAlign = TextAlign.Center)
        }

        Spacer(Modifier.height(36.dp))
        Button(
            onClick = {
                authError = null
                showBiometricPrompt(
                    activity = context,
                    onSuccess = { onSuccess() },
                    onError = { err ->
                        authError = err
                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                    }
                )
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Unlock with Biometrics / PIN", fontSize = 16.sp)
        }

        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onLogout) {
            Text("Sign Out / Switch Account")
        }
    }
}

@Composable
fun ManualLoginScreen(onLoginSuccess: () -> Unit) {
    var isSignUp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var isLinkSent by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val auth = remember { FirebaseAuth.getInstance() }
    val db = remember { FirebaseFirestore.getInstance() }

    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(painter = painterResource(id = R.drawable.app_logo), contentDescription = "Logo", modifier = Modifier.size(150.dp))

        Spacer(Modifier.height(24.dp))

        Text(
            text = "Sign in with your official @iiitg.ac.in account. For administrative access, contact IIITG Administration / IT Cell.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 16.dp).fillMaxWidth()
        )

        if (!isLinkSent) {
            Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(4.dp)) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(text = if (isSignUp) "New Account" else "Official Login", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(16.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it.trim().lowercase() },
                        label = { Text("Email Address") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )

                    if (!isSignUp) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                            TextButton(onClick = {
                                if (email.isNotEmpty()) {
                                    auth.sendPasswordResetEmail(email)
                                        .addOnSuccessListener {
                                            Toast.makeText(context, "Reset link sent!", Toast.LENGTH_SHORT).show()
                                        }
                                        .addOnFailureListener { e ->
                                            Toast.makeText(context, e.localizedMessage ?: "Failed to send reset link", Toast.LENGTH_SHORT).show()
                                        }
                                } else {
                                    Toast.makeText(context, "Enter email first", Toast.LENGTH_SHORT).show()
                                }
                            }) {
                                Text("Forgot Password?", fontSize = 12.sp)
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Button(
                        onClick = {
                            if (email.isEmpty() || password.isEmpty()) {
                                Toast.makeText(context, "Fill all fields", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            isLoading = true
                            val cleanEmail = email.trim().lowercase()

                            if (isSignUp) {
                                if (cleanEmail.endsWith("@iiitg.ac.in")) {
                                    proceedToRegister(cleanEmail, password, auth, context, { isLoading = false; isLinkSent = true }, { isLoading = false })
                                } else {
                                    db.collection("admins").document(cleanEmail).get().addOnSuccessListener { doc ->
                                        if (doc.exists()) {
                                            proceedToRegister(cleanEmail, password, auth, context, { isLoading = false; isLinkSent = true }, { isLoading = false })
                                        } else {
                                            isLoading = false
                                            Toast.makeText(context, "Registration denied: Unauthorized domain.", Toast.LENGTH_LONG).show()
                                        }
                                    }.addOnFailureListener {
                                        isLoading = false
                                        Toast.makeText(context, "Whitelist check failed.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            } else {
                                attemptFirebaseLogin(cleanEmail, password, auth, onLoginSuccess, context) { isLoading = false }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        enabled = !isLoading
                    ) {
                        if (isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                        else Text(if (isSignUp) "Send Verification Link" else "Login")
                    }

                    TextButton(onClick = { isSignUp = !isSignUp }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (isSignUp) "Already have an account? Login" else "New Member? Register Here")
                    }
                }
            }
        } else {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD))) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Email, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(16.dp))
                    Text("Check Your Email", fontWeight = FontWeight.Bold)
                    Text("Verification link sent to $email.", textAlign = TextAlign.Center)

                    Spacer(Modifier.height(24.dp))

                    Button(
                        onClick = {
                            auth.signOut()
                            isLinkSent = false
                            isSignUp = false
                            Toast.makeText(context, "Verification step done. Please login.", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("I Have Verified - Go to Login")
                    }
                }
            }
        }
    }
}

private fun proceedToRegister(
    email: String,
    pass: String,
    auth: FirebaseAuth,
    context: Context,
    onSuccess: () -> Unit,
    onFailure: () -> Unit
) {
    auth.createUserWithEmailAndPassword(email, pass)
        .addOnSuccessListener { result ->
            result.user?.sendEmailVerification()
                ?.addOnSuccessListener {
                    auth.signOut()
                    onSuccess()
                }
                ?.addOnFailureListener { e ->
                    auth.signOut()
                    Toast.makeText(context, e.localizedMessage ?: "Failed to send verification email", Toast.LENGTH_LONG).show()
                    onFailure()
                }
        }
        .addOnFailureListener {
            Toast.makeText(context, it.localizedMessage ?: "Registration failed", Toast.LENGTH_LONG).show()
            onFailure()
        }
}

private fun attemptFirebaseLogin(
    email: String,
    pass: String,
    auth: FirebaseAuth,
    onSuccess: () -> Unit,
    context: Context,
    onDone: () -> Unit
) {
    auth.signInWithEmailAndPassword(email, pass)
        .addOnSuccessListener { result ->
            if (result.user?.isEmailVerified == true) {
                onDone()
                onSuccess()
            } else {
                auth.signOut()
                onDone()
                Toast.makeText(context, "Verify your email first!", Toast.LENGTH_SHORT).show()
            }
        }
        .addOnFailureListener {
            onDone()
            Toast.makeText(context, it.localizedMessage ?: "Login failed", Toast.LENGTH_LONG).show()
        }
}
