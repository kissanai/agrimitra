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

package com.google.ai.edge.gallery.ui.llmchat

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.viewModelScope
import com.google.ai.edge.gallery.common.processLlmResponse
import com.google.ai.edge.gallery.data.ConfigKey
import com.google.ai.edge.gallery.data.Model
import com.google.ai.edge.gallery.data.TASK_LLM_CHAT
import com.google.ai.edge.gallery.data.Task
import com.google.ai.edge.gallery.ui.common.rag.RagHelper
import com.google.ai.edge.gallery.ui.common.TranslationHelper
import com.google.ai.edge.gallery.ui.common.UserLanguage
import com.google.ai.edge.gallery.ui.common.chat.ChatMessageAudioClip
import com.google.ai.edge.gallery.ui.common.chat.ChatMessageBenchmarkLlmResult
import com.google.ai.edge.gallery.ui.common.chat.ChatMessageLoading
import com.google.ai.edge.gallery.ui.common.chat.ChatMessageText
import com.google.ai.edge.gallery.ui.common.chat.ChatMessageType
import com.google.ai.edge.gallery.ui.common.chat.ChatMessageWarning
import com.google.ai.edge.gallery.ui.common.chat.ChatSide
import com.google.ai.edge.gallery.ui.common.chat.ChatViewModel
import com.google.ai.edge.gallery.ui.common.chat.Stat
import com.google.ai.edge.gallery.ui.modelmanager.ModelManagerViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val TAG = "AGLlmChatViewModel"
private val STATS =
  listOf(
    Stat(id = "time_to_first_token", label = "1st token", unit = "sec"),
    Stat(id = "prefill_speed", label = "Prefill speed", unit = "tokens/s"),
    Stat(id = "decode_speed", label = "Decode speed", unit = "tokens/s"),
    Stat(id = "latency", label = "Latency", unit = "sec"),
  )

open class LlmChatViewModelBase(val curTask: Task) : ChatViewModel(task = curTask) {
  
  private var ragHelper: RagHelper? = null
  private var translationHelper: TranslationHelper? = null
  private var userLanguage: UserLanguage = UserLanguage.ENGLISH
  private var isRagEnhanced = false // Track if current query was RAG-enhanced
  
  /**
   * Initialize RAG with the provided context
   */
  fun initializeRag(context: Context) {
    viewModelScope.launch {
      try {
        Log.d(TAG, "🔍 Initializing RAG for LLM Chat")
        ragHelper = RagHelper(context)
        val success = ragHelper?.initialize() ?: false
        
        if (success) {
          Log.d(TAG, "✅ RAG initialized successfully")
          val info = ragHelper?.getDocumentInfo()
          Log.d(TAG, "📚 Document info: $info")
        } else {
          Log.e(TAG, "❌ Failed to initialize RAG")
          ragHelper = null
        }
      } catch (e: Exception) {
        Log.e(TAG, "❌ Error initializing RAG", e)
        ragHelper = null
      }
    }
  }
  
  /**
   * Initialize translation with the provided context
   */
  fun initializeTranslation(context: Context) {
    viewModelScope.launch {
      try {
        Log.d(TAG, "🔤 Initializing translation for LLM Chat")
        translationHelper = TranslationHelper(context)
        val success = translationHelper?.initialize() ?: false
        
        if (success) {
          Log.d(TAG, "✅ Translation initialized successfully")
        } else {
          Log.e(TAG, "❌ Failed to initialize translation")
          translationHelper = null
        }
      } catch (e: Exception) {
        Log.e(TAG, "❌ Error initializing translation", e)
        translationHelper = null
      }
    }
  }
  
  /**
   * Set user language preference
   */
  fun setUserLanguage(language: UserLanguage) {
    userLanguage = language
    Log.d(TAG, "🌐 User language set to: $language")
  }
  
  /**
   * Get current user language
   */
  fun getUserLanguage(): UserLanguage = userLanguage
  
    /**
   * Custom method to update message content with RAG cleaning
   */
  fun updateLastTextMessageContentIncrementallyWithRagCleaning(
    model: Model,
    partialContent: String,
    latencyMs: Float,
  ) {
    val lastMessage = getLastMessage(model = model)
    if (lastMessage is ChatMessageText) {
      val rawContent = "${lastMessage.content}${partialContent}"
      
      // Clean the content if it was RAG-enhanced
      val cleanedContent = if (isRagEnhanced && ragHelper != null) {
        val cleaned = ragHelper!!.cleanResponse(rawContent)
        Log.d(TAG, "🧹 Cleaned RAG response: ${cleaned.take(100)}...")
        cleaned
      } else {
        rawContent
      }
      
      // Handle translation in a coroutine
      viewModelScope.launch {
        var finalContent = cleanedContent
        
        // Translate response if user language is Hindi
        if (userLanguage == UserLanguage.HINDI && translationHelper?.isReady() == true) {
          try {
            Log.d(TAG, "🔄 Translating response from English to Hindi: '${cleanedContent.take(100)}...'")
            finalContent = translationHelper!!.translateEnglishToHindi(cleanedContent)
            Log.d(TAG, "✅ Response translated to Hindi: '${finalContent.take(100)}...'")
          } catch (e: Exception) {
            Log.e(TAG, "❌ Translation failed, using original response", e)
            finalContent = cleanedContent
          }
        }
        
        val newContent = processLlmResponse(response = finalContent)
        val newLastMessage =
          ChatMessageText(
            content = newContent,
            side = lastMessage.side,
            latencyMs = latencyMs,
            accelerator = lastMessage.accelerator,
          )
        
        // Remove the old message and add the updated one
        removeLastMessage(model = model)
        addMessage(model = model, message = newLastMessage)
      }
    }
  }
  
  fun generateResponse(
    model: Model,
    input: String,
    images: List<Bitmap> = listOf(),
    audioMessages: List<ChatMessageAudioClip> = listOf(),
    onError: () -> Unit,
  ) {
    val accelerator = model.getStringConfigValue(key = ConfigKey.ACCELERATOR, defaultValue = "")
    viewModelScope.launch(Dispatchers.Default) {
      setInProgress(true)
      setPreparing(true)
      
      // Translate input if user language is Hindi
      var translatedInput = input
      if (userLanguage == UserLanguage.HINDI && translationHelper?.isReady() == true) {
        try {
          Log.d(TAG, "🔄 Translating user input from Hindi to English: '$input'")
          translatedInput = translationHelper!!.translateHindiToEnglish(input)
          Log.d(TAG, "✅ Input translated to English: '$translatedInput'")
        } catch (e: Exception) {
          Log.e(TAG, "❌ Translation failed, using original input", e)
          translatedInput = input
        }
      }
      
      // Enhance input with RAG if available
      val enhancedInput = if (ragHelper?.isReady() == true) {
        try {
          Log.d(TAG, "🔍 Enhancing query with RAG: '$translatedInput'")
          val ragResult = ragHelper!!.enhanceQuery(translatedInput)
          isRagEnhanced = ragResult.relevantChunks.isNotEmpty()
          Log.d(TAG, "✅ Query enhanced with ${ragResult.relevantChunks.size} context chunks")
          Log.d(TAG, "📝 Enhanced query length: ${ragResult.enhancedQuery.length} characters")
          ragResult.enhancedQuery
        } catch (e: Exception) {
          Log.e(TAG, "❌ Error enhancing query with RAG, using original", e)
          isRagEnhanced = false
          translatedInput
        }
      } else {
        Log.d(TAG, "📝 RAG not available, using original query")
        isRagEnhanced = false
        translatedInput
      }

      // Loading.
      addMessage(model = model, message = ChatMessageLoading(accelerator = accelerator))

      // Wait for instance to be initialized.
      while (model.instance == null) {
        delay(100)
      }
      delay(500)

      // Run inference.
      val instance = model.instance as LlmModelInstance
      var prefillTokens = instance.session.sizeInTokens(enhancedInput)
      prefillTokens += images.size * 257
      for (audioMessage in audioMessages) {
        // 150ms = 1 audio token
        val duration = audioMessage.getDurationInSeconds()
        prefillTokens += (duration * 1000f / 150f).toInt()
      }

      var firstRun = true
      var timeToFirstToken = 0f
      var firstTokenTs = 0L
      var decodeTokens = 0
      var prefillSpeed = 0f
      var decodeSpeed: Float
      val start = System.currentTimeMillis()

      try {
        LlmChatModelHelper.runInference(
          model = model,
          input = enhancedInput,
          images = images,
          audioClips = audioMessages.map { it.genByteArrayForWav() },
          resultListener = { partialResult, done ->
            val curTs = System.currentTimeMillis()

            if (firstRun) {
              firstTokenTs = System.currentTimeMillis()
              timeToFirstToken = (firstTokenTs - start) / 1000f
              prefillSpeed = prefillTokens / timeToFirstToken
              firstRun = false
              setPreparing(false)
            } else {
              decodeTokens++
            }

            // Remove the last message if it is a "loading" message.
            // This will only be done once.
            val lastMessage = getLastMessage(model = model)
            if (lastMessage?.type == ChatMessageType.LOADING) {
              removeLastMessage(model = model)

              // Add an empty message that will receive streaming results.
              addMessage(
                model = model,
                message =
                  ChatMessageText(content = "", side = ChatSide.AGENT, accelerator = accelerator),
              )
            }

            // Incrementally update the streamed partial results.
            val latencyMs: Long = if (done) System.currentTimeMillis() - start else -1
            updateLastTextMessageContentIncrementallyWithRagCleaning(
              model = model,
              partialContent = partialResult,
              latencyMs = latencyMs.toFloat(),
            )

            if (done) {
              setInProgress(false)

              decodeSpeed = decodeTokens / ((curTs - firstTokenTs) / 1000f)
              if (decodeSpeed.isNaN()) {
                decodeSpeed = 0f
              }

              if (lastMessage is ChatMessageText) {
                updateLastTextMessageLlmBenchmarkResult(
                  model = model,
                  llmBenchmarkResult =
                    ChatMessageBenchmarkLlmResult(
                      orderedStats = STATS,
                      statValues =
                        mutableMapOf(
                          "prefill_speed" to prefillSpeed,
                          "decode_speed" to decodeSpeed,
                          "time_to_first_token" to timeToFirstToken,
                          "latency" to (curTs - start).toFloat() / 1000f,
                        ),
                      running = false,
                      latencyMs = -1f,
                      accelerator = accelerator,
                    ),
                )
              }
            }
          },
          cleanUpListener = {
            setInProgress(false)
            setPreparing(false)
          },
        )
      } catch (e: Exception) {
        Log.e(TAG, "Error occurred while running inference", e)
        setInProgress(false)
        setPreparing(false)
        onError()
      }
    }
  }

  fun stopResponse(model: Model) {
    Log.d(TAG, "Stopping response for model ${model.name}...")
    if (getLastMessage(model = model) is ChatMessageLoading) {
      removeLastMessage(model = model)
    }
    viewModelScope.launch(Dispatchers.Default) {
      setInProgress(false)
      val instance = model.instance as LlmModelInstance
      instance.session.cancelGenerateResponseAsync()
    }
  }

  fun resetSession(model: Model) {
    viewModelScope.launch(Dispatchers.Default) {
      setIsResettingSession(true)
      clearAllMessages(model = model)
      stopResponse(model = model)

      while (true) {
        try {
          LlmChatModelHelper.resetSession(model = model)
          break
        } catch (e: Exception) {
          Log.d(TAG, "Failed to reset session. Trying again")
        }
        delay(200)
      }
      setIsResettingSession(false)
    }
  }

  fun runAgain(model: Model, message: ChatMessageText, onError: () -> Unit) {
    viewModelScope.launch(Dispatchers.Default) {
      // Wait for model to be initialized.
      while (model.instance == null) {
        delay(100)
      }

      // Clone the clicked message and add it.
      addMessage(model = model, message = message.clone())

      // Run inference.
      generateResponse(model = model, input = message.content, onError = onError)
    }
  }

  fun handleError(
    context: Context,
    model: Model,
    modelManagerViewModel: ModelManagerViewModel,
    triggeredMessage: ChatMessageText?,
  ) {
    // Clean up.
    modelManagerViewModel.cleanupModel(task = task, model = model)

    // Remove the "loading" message.
    if (getLastMessage(model = model) is ChatMessageLoading) {
      removeLastMessage(model = model)
    }

    // Remove the last Text message.
    if (getLastMessage(model = model) == triggeredMessage) {
      removeLastMessage(model = model)
    }

    // Add a warning message for re-initializing the session.
    addMessage(
      model = model,
      message = ChatMessageWarning(content = "Error occurred. Re-initializing the session."),
    )

    // Add the triggered message back.
    if (triggeredMessage != null) {
      addMessage(model = model, message = triggeredMessage)
    }

    // Re-initialize the session/engine.
    modelManagerViewModel.initializeModel(context = context, task = task, model = model)

    // Re-generate the response automatically.
    if (triggeredMessage != null) {
      generateResponse(model = model, input = triggeredMessage.content, onError = {})
    }
  }
}

@HiltViewModel
class LlmChatViewModel @Inject constructor(@ApplicationContext private val context: Context) : LlmChatViewModelBase(curTask = TASK_LLM_CHAT) {
  
  init {
    Log.d(TAG, "💬 LlmChatViewModel created")
    Log.d(TAG, "💬 Task: ${task.type} with ${task.models.size} models")
    task.models.forEachIndexed { index, model ->
      Log.d(TAG, "💬 Model[$index]: ${model.name} - staticPath: ${model.staticPath}")
    }
    
    // Initialize RAG
    Log.d(TAG, "🔍 Starting RAG initialization")
    initializeRag(context)
    
    // Initialize translation
    Log.d(TAG, "🔤 Starting translation initialization")
    initializeTranslation(context)
  }
}


