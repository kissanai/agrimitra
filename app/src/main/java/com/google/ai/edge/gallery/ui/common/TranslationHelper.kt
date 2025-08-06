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

import android.content.Context
import android.util.Log
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val TAG = "TranslationHelper"

class TranslationHelper(private val context: Context) {
    
    private var englishToHindiTranslator: com.google.mlkit.nl.translate.Translator? = null
    private var hindiToEnglishTranslator: com.google.mlkit.nl.translate.Translator? = null
    private var isInitialized = false
    
    suspend fun initialize(): Boolean {
        return try {
            Log.d(TAG, "🔤 Initializing translation models...")
            
            // Create English to Hindi translator
            val englishToHindiOptions = TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.ENGLISH)
                .setTargetLanguage(TranslateLanguage.HINDI)
                .build()
            englishToHindiTranslator = Translation.getClient(englishToHindiOptions)
            
            // Create Hindi to English translator
            val hindiToEnglishOptions = TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.HINDI)
                .setTargetLanguage(TranslateLanguage.ENGLISH)
                .build()
            hindiToEnglishTranslator = Translation.getClient(hindiToEnglishOptions)
            
            // Download models
            Log.d(TAG, "📥 Downloading English to Hindi translation model...")
            englishToHindiTranslator?.downloadModelIfNeeded()
            
            Log.d(TAG, "📥 Downloading Hindi to English translation model...")
            hindiToEnglishTranslator?.downloadModelIfNeeded()
            
            isInitialized = true
            Log.d(TAG, "✅ Translation models initialized successfully")
            true
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to initialize translation models", e)
            isInitialized = false
            false
        }
    }
    
    suspend fun translateEnglishToHindi(text: String): String {
        if (!isInitialized || englishToHindiTranslator == null) {
            Log.w(TAG, "⚠️ Translator not initialized, returning original text")
            return text
        }
        
        return try {
            Log.d(TAG, "🔄 Translating English to Hindi: '$text'")
            val translatedText = translateText(englishToHindiTranslator!!, text)
            Log.d(TAG, "✅ Translated to Hindi: '$translatedText'")
            translatedText
        } catch (e: Exception) {
            Log.e(TAG, "❌ Translation failed, returning original text", e)
            text
        }
    }
    
    suspend fun translateHindiToEnglish(text: String): String {
        if (!isInitialized || hindiToEnglishTranslator == null) {
            Log.w(TAG, "⚠️ Translator not initialized, returning original text")
            return text
        }
        
        return try {
            Log.d(TAG, "🔄 Translating Hindi to English: '$text'")
            val translatedText = translateText(hindiToEnglishTranslator!!, text)
            Log.d(TAG, "✅ Translated to English: '$translatedText'")
            translatedText
        } catch (e: Exception) {
            Log.e(TAG, "❌ Translation failed, returning original text", e)
            text
        }
    }
    
    private suspend fun translateText(
        translator: com.google.mlkit.nl.translate.Translator,
        text: String
    ): String = suspendCancellableCoroutine { continuation ->
        translator.translate(text)
            .addOnSuccessListener { translatedText ->
                continuation.resume(translatedText)
            }
            .addOnFailureListener { exception ->
                continuation.resumeWithException(exception)
            }
    }
    
    fun isReady(): Boolean = isInitialized
    
    fun cleanup() {
        try {
            Log.d(TAG, "🧹 Cleaning up translation models")
            englishToHindiTranslator?.close()
            hindiToEnglishTranslator?.close()
            englishToHindiTranslator = null
            hindiToEnglishTranslator = null
            isInitialized = false
            Log.d(TAG, "✅ Translation models cleaned up")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error cleaning up translation models", e)
        }
    }
} 