package com.example.biometricos.activitys

import android.Manifest
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.biometricos.components.VoiceRecordButton
import com.example.biometricos.components.WorkoutChart
import com.example.biometricos.components.WorkoutConfirmationDialog
import com.example.biometricos.components.WorkoutHistoryList

@Composable
fun HomeActivity() {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val viewModel: WorkoutViewModel = viewModel()
    val workouts by viewModel.workoutList.collectAsState()
    val scrollState = rememberScrollState()

    // Launcher para permiso de micrófono
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            if (isGranted) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.startListening()
            } else {
                Toast.makeText(context, "Permiso de audio denegado", Toast.LENGTH_SHORT).show()
            }
        }
    )

    // Verificar conexión a internet para SpeechRecognizer
    fun isNetworkAvailable(): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val activeNetwork = connectivityManager.getNetworkCapabilities(network) ?: return false
        return activeNetwork.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    Scaffold(
        containerColor = Color(0xFF121212)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(20.dp))
            
            Text(
                text = "ENTRENAMIENTO ELITE",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp
                ),
                color = Color.Green
            )

            Spacer(modifier = Modifier.height(24.dp))

            // GRÁFICA MEJORADA
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Progreso Reciente (Km)",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    WorkoutChart(workouts = workouts)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // LISTA TIPO BITÁCORA
            WorkoutHistoryList(workouts = workouts)

            Spacer(modifier = Modifier.height(32.dp))

            // SECCIÓN DE VOZ
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (viewModel.isRecording) {
                    Text(
                        text = "ESCUCHANDO...",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.Red,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = viewModel.spokenText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                } else {
                    Text(
                        text = "Mantén presionado para dictar",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                VoiceRecordButton(
                    isRecording = viewModel.isRecording,
                    onClick = {
                        if (!isNetworkAvailable()) {
                            Toast.makeText(context, "Sin conexión a internet", Toast.LENGTH_SHORT).show()
                        } else if (viewModel.isRecording) {
                            viewModel.stopListening()
                        } else {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(40.dp))
            
            Text(
                text = "\"El dolor es temporal, el orgullo es para siempre\"",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray.copy(alpha = 0.5f),
                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
            )
            
            Spacer(modifier = Modifier.height(20.dp))
        }

        // Diálogo de confirmación
        if (viewModel.showConfirmation && viewModel.extractedWorkout != null) {
            val data = viewModel.extractedWorkout!!
            WorkoutConfirmationDialog(
                value = data.value,
                unit = data.unit,
                minutes = data.minutes,
                onConfirm = {
                    viewModel.onConfirmSave()
                    Toast.makeText(context, "Entrenamiento Guardado 💪", Toast.LENGTH_LONG).show()
                },
                onDismiss = {
                    viewModel.showConfirmation = false
                    Toast.makeText(context, "Vuelve a intentarlo", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}
