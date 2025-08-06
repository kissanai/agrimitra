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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import android.util.Log

@Composable
fun MicrophoneButton(
    speechToTextHelper: SpeechToTextHelper,
    onTextRecognized: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val speechState by speechToTextHelper.state.collectAsState()
    
    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        speechToTextHelper.updatePermissionStatus(isGranted)
    }
    
    // Monitor speech recognition completion
    LaunchedEffect(speechState.hasNewText) {
        // When speech recognition completes and we have new text
        if (speechState.hasNewText && speechState.recognizedText.isNotEmpty()) {
            Log.d("MicrophoneButton", "🎤 Speech recognition completed with text: '${speechState.recognizedText}'")
            onTextRecognized(speechState.recognizedText)
            speechToTextHelper.clearRecognizedText()
        }
    }
    
    // Animated scale for listening state
    val scale by animateFloatAsState(
        targetValue = if (speechState.isListening) 1.2f else 1.0f,
        animationSpec = tween(durationMillis = 200),
        label = "microphone_scale"
    )
    
    // Animated background color
    val backgroundColor by animateFloatAsState(
        targetValue = if (speechState.isListening) 1f else 0f,
        animationSpec = tween(durationMillis = 300),
        label = "background_alpha"
    )
    
    Box(
        modifier = modifier
            .size(48.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(
                if (speechState.isListening) {
                    MaterialTheme.colorScheme.error.copy(alpha = backgroundColor)
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
            .border(
                width = 2.dp,
                color = if (speechState.isListening) {
                    MaterialTheme.colorScheme.error
                } else {
                    Color.Transparent
                },
                shape = CircleShape
            )
            .clickable {
                if (speechState.isListening) {
                    // Stop recording
                    speechToTextHelper.stopListening()
                } else {
                    // Start recording
                    if (speechState.isPermissionGranted) {
                        speechToTextHelper.startListening()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = when {
                speechState.isListening -> Icons.Filled.Stop
                speechState.isPermissionGranted -> Icons.Filled.Mic
                else -> Icons.Filled.MicOff
            },
            contentDescription = when {
                speechState.isListening -> "Stop recording"
                speechState.isPermissionGranted -> "Start voice recording"
                else -> "Microphone permission required"
            },
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )
    }
} 