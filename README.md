# Gemma 3n Impact Challenge: Empowering On-Device, Multimodal AI for Social Impact

Welcome to our project built for the **Gemma 3n Impact Challenge**. This project harnesses the power of Google's Gemma 3n—a private, offline-first, multimodal AI model—to deliver an innovative and bilingual chat interface. Our solution is designed not as a mere chatbot, but as a platform that can be extended to solve meaningful, real-world problems in areas such as accessibility, education, healthcare, environmental sustainability, and crisis response.

## Overview

Gemma 3n is Google’s groundbreaking on-device AI model that brings real-time, multimodal intelligence directly to mobile devices. The project capitalizes on this technology by offering:

- **Privacy-first Offline Capabilities**: All processing occurs locally, ensuring user data is protected.
- **Multimodal Interactions**: Support for text, images, and audio inputs.
- **Bilingual Support**: A built-in language selection that enables users to interact seamlessly in English or Hindi.
- **Retrieval-Augmented Generation (RAG)**: Integration of context from local PDF documents enriches the AI responses with domain-specific knowledge.
- **Speech-to-Text Integration**: Voice input capabilities make the chat experience natural and accessible.

## Features

- **Multimodal AI Chat Interface**

  - Real-time responses powered by on-device Gemma 3n.
  - Supports text, image, and audio-based interactions.

- **Offline and Privacy-First**

  - Fully functional without internet connectivity.
  - Ensures complete user data privacy by processing on-device.

- **Bilingual Chat Experience**

  - **Language Selection Dialog**: Users choose their preferred language (English or Hindi) at launch.
  - **Automatic Translation**: Hindi inputs are translated to English before processing, and model responses are translated back to Hindi using Google ML Kit.

- **Enhanced AI with RAG**

  - Retrieves relevant context from locally stored PDF documents to produce informed and accurate responses.

- **Clean and Minimal UI**
  - Built with Jetpack Compose for a modern, intuitive, and clutter-free user experience.
  - Eliminated unnecessary buttons such as ‘Settings’, ‘Back’, and other extraneous actions for a focused chat experience.

## Architecture & Technologies

- **Gemma 3n**: On-device multimodal model optimizing performance and memory using innovations like Per-Layer Embeddings (PLE).
- **Jetpack Compose**: Declarative UI framework for building a sleek and dynamic user interface.
- **Hilt Dependency Injection**: Simplifies dependency management across the application.
- **Google ML Kit Translation**: Provides on-device translation between Hindi and English without requiring network connectivity.
- **RAG (Retrieval-Augmented Generation)**: Seamlessly integrates contextual information from offline PDF documents.
- **Speech-to-Text Integration**: Enables voice-driven interaction, powering natural language input.

## How It Works

1. **Language Selection at Launch**

   - Users are prompted to select either English or Hindi via a clean, card-based dialog.
   - The choice is saved for subsequent translation of both user input and model responses.

2. **Input Processing**
   - If Hindi is selected, user queries are translated from Hindi to English using ML Kit before being processed by the model.
3. **Response Generation & Enhancement**

   - The Gemma 3n model generates a response that is optionally augmented with context from a local PDF knowledge base.
   - If Hindi is the chosen language, the response is translated from English to Hindi before it is displayed.

4. **Additional Interactions**
   - Users can also interact via images and audio.
   - Speech-to-text integration further enhances user experience through natural voice interactions.

## Getting Started

### Prerequisites

- **Android Studio** with the latest Android SDK.
- **A modern Android device or emulator** (Android 8.0+ recommended).

### Setup Instructions

1. **Clone the Repository**

   ```bash
   git clone <your-repository-link>
   cd <your-repository-directory>
   ```

2. **Open in Android Studio**

   - Open the project in Android Studio.
   - Let the Gradle sync and build complete.

3. **Setup Gemma Model on Device**

   First create gemma directory:

   ```bash
   adb shell mkdir -p /data/local/tmp/gemma
   ```

   To copy model and tokenizer:

   ```bash
   # Copy the main model file
   adb push /path/to/gemma-3n-E2B-it-int4.task /data/local/tmp/gemma/
   ```

4. **Run the App**
   - Deploy the app on an emulator or any Android device.
   - On launch, select your desired language (English or Hindi), then enjoy the bilingual chat experience powered by Gemma 3n.

## Impact & Vision

This project is more than just an AI chatbot—it’s a platform designed to tackle real-world challenges:

- **Enhance Accessibility**: Develop tools for real-time translation and transcription, making communication easier for the hearing-impaired and visually impaired.
- **Revolutionize Education**: Design interactive and offline-ready learning experiences to bridge the digital divide in low-connectivity regions.
- **Improve Healthcare**: Build applications that offer mental health support and personal wellness coaching in a privacy-first manner.
- **Promote Environmental Sustainability & Crisis Response**: Utilize multimodal data (image, audio, text) to assist with environmental monitoring or provide critical information during emergencies.

This project is licensed under the [Apache License 2.0](http://www.apache.org/licenses/LICENSE-2.0).

## Acknowledgments

- **Google and Gemma 3n Team**: For providing cutting-edge on-device AI technology.
- **ML Kit Team**: For their robust, on-device translation capabilities.
- **Open-Source Community**: For continuous innovation and support.

---

_The future of AI is personal, private, and powerful. With Gemma 3n, we bring state-of-the-art, offline-first AI to your fingertips, enabling solutions that create meaningful change in the world._
