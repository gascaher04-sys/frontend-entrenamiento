package com.example.biometricos.activitys

import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.biometricos.dominios.Workout
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WorkoutViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val workoutDao = db.workoutDao()
    private val apiService = WorkoutApiService.create()

    val workoutList: StateFlow<List<Workout>> = workoutDao.getAllWorkouts()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    var isRecording by mutableStateOf(false)
    var spokenText by mutableStateOf("")
    var extractedWorkout by mutableStateOf<ExtractedData?>(null)
    var showConfirmation by mutableStateOf(false)

    private val speechRecognizer: SpeechRecognizer = SpeechRecognizer.createSpeechRecognizer(application)

    init {
        // Al iniciar la app, intentamos sincronizar lo pendiente
        viewModelScope.launch {
            delay(1000) // Esperar un momento a que Room esté listo
            syncPendingWorkouts()
        }
    }

    data class ExtractedData(val value: Float, val unit: String, val minutes: Int)

    fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }

        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { 
                isRecording = true 
                extractedWorkout = null
                spokenText = ""
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isRecording = false }
            override fun onError(error: Int) { isRecording = false }
            override fun onResults(results: Bundle?) {
                val data = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = data?.get(0) ?: ""
                spokenText = text
                processText(text)
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val data = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                spokenText = data?.get(0) ?: ""
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        speechRecognizer.startListening(intent)
    }

    fun stopListening() {
        speechRecognizer.stopListening()
        isRecording = false
    }

    private fun processText(text: String) {
        val lowercase = text.lowercase()
        val numberRegex = "(\\d+\\.?\\d*)".toRegex()
        val matches = numberRegex.findAll(lowercase).toList()

        if (matches.size >= 2) {
            val value = matches[0].value.replace(",", ".").toFloatOrNull() ?: 0f
            val minutes = matches[1].value.toIntOrNull() ?: 0
            val unit = if (lowercase.contains("km") || lowercase.contains("kilómetros")) "km" else "m"
            
            extractedWorkout = ExtractedData(value, unit, minutes)
            showConfirmation = true
        }
    }

    fun onConfirmSave() {
        extractedWorkout?.let { data ->
            val sdf = SimpleDateFormat("dd/MM", Locale.getDefault())
            val newWorkout = Workout(
                type = "Running",
                value = data.value,
                unit = data.unit,
                durationMinutes = data.minutes,
                date = sdf.format(Date()),
                isSynced = false 
            )

            viewModelScope.launch {
                // 1. Guardar en ROOM
                workoutDao.insertWorkout(newWorkout)
                
                // 2. Intentar subir TODOS los pendientes (incluyendo el nuevo)
                delay(500) // Breve pausa para que Room se asiente
                syncPendingWorkouts()
            }
        }
        showConfirmation = false
        extractedWorkout = null
    }

    /**
     * Busca todos los registros con isSynced = false y los envía al backend.
     */
    fun syncPendingWorkouts() {
        viewModelScope.launch {
            try {
                // Obtenemos la lista actual directamente de Room
                val allFromDb = workoutDao.getAllWorkouts().first()
                val pending = allFromDb.filter { !it.isSynced }
                
                if (pending.isEmpty()) {
                    Log.d("Sync", "No hay registros pendientes por sincronizar.")
                    return@launch
                }

                Log.d("Sync", "Encontrados ${pending.size} registros pendientes...")

                pending.forEach { workout ->
                    try {
                        val response = apiService.syncWorkout(workout)
                        if (response.isSuccessful) {
                            workoutDao.updateWorkout(workout.copy(isSynced = true))
                            Log.d("Sync", "ID ${workout.id} subido con éxito.")
                        } else {
                            Log.e("Sync", "Error en servidor para ID ${workout.id}: ${response.code()}")
                        }
                    } catch (e: Exception) {
                        Log.e("Sync", "Fallo de conexión para un registro: ${e.message}")
                    }
                }
            } catch (e: Exception) {
                Log.e("Sync", "Error general en el proceso de sincronización: ${e.message}")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechRecognizer.destroy()
    }
}
