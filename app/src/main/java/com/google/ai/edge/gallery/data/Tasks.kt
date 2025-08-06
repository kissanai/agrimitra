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

package com.google.ai.edge.gallery.data

import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Mms
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.graphics.vector.ImageVector
import com.google.ai.edge.gallery.R

/** Type of task. */
enum class TaskType(val label: String, val id: String) {
  LLM_CHAT(label = "AgriMitra", id = "llm_chat"),
  LLM_PROMPT_LAB(label = "Prompt Lab", id = "llm_prompt_lab"),
  LLM_ASK_IMAGE(label = "Ask Image", id = "llm_ask_image"),
  LLM_ASK_AUDIO(label = "Audio Scribe", id = "llm_ask_audio"),
  TEST_TASK_1(label = "Test task 1", id = "test_task_1"),
  TEST_TASK_2(label = "Test task 2", id = "test_task_2"),
}

/** Data class for a task listed in home screen. */
data class Task(
  /** Type of the task. */
  val type: TaskType,

  /** Icon to be shown in the task tile. */
  val icon: ImageVector? = null,

  /** Vector resource id for the icon. This precedes the icon if both are set. */
  val iconVectorResourceId: Int? = null,

  /** List of models for the task. */
  val models: MutableList<Model>,

  /** Description of the task. */
  val description: String,

  /** Documentation url for the task. */
  val docUrl: String = "",

  /** Source code url for the model-related functions. */
  val sourceCodeUrl: String = "",

  /** Placeholder text for the name of the agent shown above chat messages. */
  @StringRes val agentNameRes: Int = R.string.chat_generic_agent_name,

  /** Placeholder text for the text input field. */
  @StringRes val textInputPlaceHolderRes: Int = R.string.chat_textinput_placeholder,

  // The following fields are managed by the app. Don't need to set manually.
  var index: Int = -1,
  val updateTrigger: MutableState<Long> = mutableLongStateOf(0),
)

val TASK_LLM_CHAT =
  Task(
    type = TaskType.LLM_CHAT,
    icon = Icons.Outlined.Forum,
    models = mutableListOf(),
    description = "Chat with on-device large language models",
    docUrl = "https://ai.google.dev/edge/mediapipe/solutions/genai/llm_inference/android",
    sourceCodeUrl =
      "https://github.com/google-ai-edge/gallery/blob/main/Android/src/app/src/main/java/com/google/ai/edge/gallery/ui/llmchat/LlmChatModelHelper.kt",
    textInputPlaceHolderRes = R.string.text_input_placeholder_llm_chat,
  )

val TASK_LLM_PROMPT_LAB =
  Task(
    type = TaskType.LLM_PROMPT_LAB,
    icon = Icons.Outlined.Widgets,
    models = mutableListOf(),
    description = "Single turn use cases with on-device large language models",
    docUrl = "https://ai.google.dev/edge/mediapipe/solutions/genai/llm_inference/android",
    sourceCodeUrl =
      "https://github.com/google-ai-edge/gallery/blob/main/Android/src/app/src/main/java/com/google/ai/edge/gallery/ui/llmchat/LlmChatModelHelper.kt",
    textInputPlaceHolderRes = R.string.text_input_placeholder_llm_chat,
  )

val TASK_LLM_ASK_IMAGE =
  Task(
    type = TaskType.LLM_ASK_IMAGE,
    icon = Icons.Outlined.Mms,
    models = mutableListOf(),
    description = "Ask questions about images with on-device large language models",
    docUrl = "https://ai.google.dev/edge/mediapipe/solutions/genai/llm_inference/android",
    sourceCodeUrl =
      "https://github.com/google-ai-edge/gallery/blob/main/Android/src/app/src/main/java/com/google/ai/edge/gallery/ui/llmchat/LlmChatModelHelper.kt",
    textInputPlaceHolderRes = R.string.text_input_placeholder_llm_chat,
  )

val TASK_LLM_ASK_AUDIO =
  Task(
    type = TaskType.LLM_ASK_AUDIO,
    icon = Icons.Outlined.Mic,
    models = mutableListOf(),
    description =
      "Instantly transcribe and/or translate audio clips using on-device large language models",
    docUrl = "https://ai.google.dev/edge/mediapipe/solutions/genai/llm_inference/android",
    sourceCodeUrl =
      "https://github.com/google-ai-edge/gallery/blob/main/Android/src/app/src/main/java/com/google/ai/edge/gallery/ui/llmchat/LlmChatModelHelper.kt",
    textInputPlaceHolderRes = R.string.text_input_placeholder_llm_chat,
  )

/** Static Gemma model */
val STATIC_GEMMA_MODEL = Model(
  name = "Gemma 3B E2B Int4",
  downloadFileName = "gemma-3n-E2B-it-int4.task",
  url = "", // No download needed, using static path
  sizeInBytes = 0L,
  imported = true, // Mark as imported to use static path
  staticPath = "/data/local/tmp/gemma/gemma-3n-E2B-it-int4.task", // Your static path
  info = "Gemma 3B model for chat interactions",
  llmSupportImage = false,
  llmSupportAudio = false,
  showRunAgainButton = false, // Hide "Run Again" button
  showBenchmarkButton = false, // Hide "Benchmark" button
  bestForTaskTypes = listOf("llm_chat"),
  configs = createLlmChatConfigs(
    defaultTopK = DEFAULT_TOPK,
    defaultTopP = DEFAULT_TOPP,
    defaultTemperature = DEFAULT_TEMPERATURE,
    defaultMaxToken = DEFAULT_MAX_TOKEN,
    accelerators = DEFAULT_ACCELERATORS
  )
)

/** Simplified tasks - only LLM Chat */
val TASKS: List<Task> = listOf(TASK_LLM_CHAT)

fun getModelByName(name: String): Model? {
  for (task in TASKS) {
    for (model in task.models) {
      if (model.name == name) {
        return model
      }
    }
  }
  return null
}

fun processTasks() {
  Log.d("Tasks", "⚙️ processTasks() called")
  
  // Add static Gemma model to LLM Chat task
  Log.d("Tasks", "⚙️ Clearing TASK_LLM_CHAT models (currently has: ${TASK_LLM_CHAT.models.size})")
  TASK_LLM_CHAT.models.clear()
  
  Log.d("Tasks", "⚙️ Adding STATIC_GEMMA_MODEL to TASK_LLM_CHAT")
  Log.d("Tasks", "⚙️ STATIC_GEMMA_MODEL details:")
  Log.d("Tasks", "⚙️   Name: ${STATIC_GEMMA_MODEL.name}")
  Log.d("Tasks", "⚙️   StaticPath: ${STATIC_GEMMA_MODEL.staticPath}")
  Log.d("Tasks", "⚙️   Imported: ${STATIC_GEMMA_MODEL.imported}")
  TASK_LLM_CHAT.models.add(STATIC_GEMMA_MODEL)
  Log.d("Tasks", "⚙️ TASK_LLM_CHAT now has: ${TASK_LLM_CHAT.models.size} models")
  
  for ((index, task) in TASKS.withIndex()) {
    Log.d("Tasks", "⚙️ Processing task[$index]: ${task.type} with ${task.models.size} models")
    task.index = index
    
    for ((modelIndex, model) in task.models.withIndex()) {
      Log.d("Tasks", "⚙️   Model[$modelIndex]: ${model.name} - calling preProcess()")
      model.preProcess()
    }
    
    // Move the model that is best for this task to the front.
    val bestModel = task.models.find { it.bestForTaskTypes.contains(task.type.id) }
    if (bestModel != null) {
      Log.d("Tasks", "⚙️   Found best model for ${task.type}: ${bestModel.name}")
      task.models.remove(bestModel)
      task.models.add(0, bestModel)
      Log.d("Tasks", "⚙️   Moved ${bestModel.name} to front of task models")
    } else {
      Log.d("Tasks", "⚙️   No best model found for ${task.type}")
    }
  }
  
  Log.d("Tasks", "⚙️ processTasks() completed")
  Log.d("Tasks", "⚙️ Final TASK_LLM_CHAT has ${TASK_LLM_CHAT.models.size} models:")
  TASK_LLM_CHAT.models.forEachIndexed { index, model ->
    Log.d("Tasks", "⚙️   Final Model[$index]: ${model.name}")
  }
}
