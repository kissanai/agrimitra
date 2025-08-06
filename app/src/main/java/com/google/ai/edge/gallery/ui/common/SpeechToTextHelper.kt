/*
 * Copyright 2025 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.ai.edge.gallery.ui.common

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

private const val TAG = "SpeechToTextHelper"
private const val PERMISSION_REQUEST_CODE = 123

data class SpeechToTextState(
    val isListening: Boolean = false,
    val recognizedText: String = "",
    val error: String? = null,
    val isPermissionGranted: Boolean = false,
    val hasNewText: Boolean = false
)

class SpeechToTextHelper(private val context: Context) {
    
    private var speechRecognizer: SpeechRecognizer? = null
    
    private val _state = MutableStateFlow(SpeechToTextState())
    val state: StateFlow<SpeechToTextState> = _state.asStateFlow()
    
    init {
        checkPermission()
    }
    
    private fun checkPermission() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        
        _state.value = _state.value.copy(isPermissionGranted = hasPermission)
        Log.d(TAG, "Microphone permission status: $hasPermission")
    }
    
    fun updatePermissionStatus(isGranted: Boolean) {
        _state.value = _state.value.copy(isPermissionGranted = isGranted)
        if (isGranted) {
            Log.d(TAG, "✅ Microphone permission granted")
            _state.value = _state.value.copy(error = null)
        } else {
            Log.w(TAG, "❌ Microphone permission denied")
            _state.value = _state.value.copy(
                error = "Microphone permission is required for speech recognition"
            )
        }
    }
    
    fun startListening() {
        if (!_state.value.isPermissionGranted) {
            Log.w(TAG, "Cannot start listening: permission not granted")
            _state.value = _state.value.copy(
                error = "Microphone permission is required"
            )
            return
        }
        
        try {
            // Reset state
            _state.value = SpeechToTextState(
                isListening = true,
                isPermissionGranted = true
            )
            
            // Create speech recognizer
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(createRecognitionListener())
            }
            
            // Create intent
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak now...")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
            
            // Start listening
            speechRecognizer?.startListening(intent)
            Log.d(TAG, "🎤 Started listening for speech")
            
        } catch (e: Exception) {
            Log.e(TAG, "Error starting speech recognition", e)
            _state.value = _state.value.copy(
                isListening = false,
                error = "Failed to start speech recognition: ${e.message}"
            )
        }
    }
    
    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
            _state.value = _state.value.copy(isListening = false)
            Log.d(TAG, "🛑 Stopped listening for speech")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping speech recognition", e)
        }
    }
    
    fun clearRecognizedText() {
        _state.value = _state.value.copy(recognizedText = "", error = null, hasNewText = false)
    }
    
    private fun createRecognitionListener(): RecognitionListener {
        return object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                Log.d(TAG, "🎤 Ready for speech")
            }
            
            override fun onBeginningOfSpeech() {
                Log.d(TAG, "🎤 Beginning of speech detected")
            }
            
            override fun onRmsChanged(rmsdB: Float) {
                // Optional: Can be used for visual feedback
            }
            
            override fun onBufferReceived(buffer: ByteArray?) {
                // Not used in this implementation
            }
            
            override fun onEndOfSpeech() {
                Log.d(TAG, "🎤 End of speech detected")
                _state.value = _state.value.copy(isListening = false)
            }
            
            override fun onError(error: Int) {
                val errorMessage = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                    SpeechRecognizer.ERROR_CLIENT -> "Client side error"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
                    SpeechRecognizer.ERROR_NETWORK -> "Network error"
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech match found"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognition service busy"
                    SpeechRecognizer.ERROR_SERVER -> "Server error"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Speech timeout"
                    else -> "Unknown error: $error"
                }
                
                Log.e(TAG, "Speech recognition error: $errorMessage")
                _state.value = _state.value.copy(
                    isListening = false,
                    error = errorMessage
                )
            }
            
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val recognizedText = matches?.firstOrNull() ?: ""
                
                Log.d(TAG, "🎤 Speech recognition results: '$recognizedText'")
                _state.value = _state.value.copy(
                    isListening = false,
                    recognizedText = recognizedText,
                    error = null,
                    hasNewText = recognizedText.isNotEmpty()
                )
            }
            
            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val partialText = matches?.firstOrNull() ?: ""
                
                if (partialText.isNotEmpty()) {
                    Log.d(TAG, "🎤 Partial results: '$partialText'")
                    _state.value = _state.value.copy(recognizedText = partialText)
                }
            }
            
            override fun onEvent(eventType: Int, params: Bundle?) {
                // Not used in this implementation
            }
        }
    }
    
    fun cleanup() {
        try {
            speechRecognizer?.destroy()
            speechRecognizer = null
            Log.d(TAG, "🧹 SpeechToTextHelper cleaned up")
        } catch (e: Exception) {
            Log.e(TAG, "Error cleaning up speech recognizer", e)
        }
    }
} 