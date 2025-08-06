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

package com.google.ai.edge.gallery.ui.common.rag

import android.content.Context
import android.util.Log
import com.itextpdf.text.pdf.PdfReader
import com.itextpdf.text.pdf.parser.PdfTextExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import kotlin.math.min

private const val TAG = "RagHelper"
private const val CHUNK_SIZE = 500 // Characters per chunk
private const val CHUNK_OVERLAP = 50 // Overlap between chunks
private const val MAX_RELEVANT_CHUNKS = 3 // Maximum chunks to include in context

data class TextChunk(
    val id: Int,
    val content: String,
    val startIndex: Int,
    val endIndex: Int
)

data class RagResult(
    val enhancedQuery: String,
    val relevantChunks: List<TextChunk>,
    val originalQuery: String
)

class RagHelper(private val context: Context) {
    
    private var documentChunks: List<TextChunk> = emptyList()
    private var isInitialized = false
    
    /**
     * Initialize RAG by loading and parsing the PDF from raw resources
     */
    suspend fun initialize(): Boolean = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "🔍 Initializing RAG with kn.pdf from raw resources")
            
            // Extract text from PDF
            val pdfText = extractTextFromPdf()
            if (pdfText.isEmpty()) {
                Log.e(TAG, "❌ Failed to extract text from PDF")
                return@withContext false
            }
            
            Log.d(TAG, "✅ Extracted ${pdfText.length} characters from PDF")
            
            // Create chunks
            documentChunks = createChunks(pdfText)
            Log.d(TAG, "✅ Created ${documentChunks.size} text chunks")
            
            isInitialized = true
            return@withContext true
            
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to initialize RAG", e)
            return@withContext false
        }
    }
    
    /**
     * Extract text content from the PDF file in raw resources
     */
    private fun extractTextFromPdf(): String {
        var inputStream: InputStream? = null
        var pdfReader: PdfReader? = null
        
        try {
            // Get PDF from raw resources
            inputStream = context.resources.openRawResource(
                context.resources.getIdentifier("kn", "raw", context.packageName)
            )
            
            // Create PDF reader
            pdfReader = PdfReader(inputStream)
            val stringBuilder = StringBuilder()
            
            // Extract text from each page
            for (pageNumber in 1..pdfReader.numberOfPages) {
                val pageText = PdfTextExtractor.getTextFromPage(pdfReader, pageNumber)
                stringBuilder.append(pageText)
                stringBuilder.append("\n\n")
                
                Log.d(TAG, "📄 Extracted text from page $pageNumber (${pageText.length} chars)")
            }
            
            return stringBuilder.toString().trim()
            
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error extracting text from PDF", e)
            return ""
        } finally {
            try {
                pdfReader?.close()
                inputStream?.close()
            } catch (e: Exception) {
                Log.e(TAG, "Error closing PDF resources", e)
            }
        }
    }
    
    /**
     * Create text chunks with overlap for better context preservation
     */
    private fun createChunks(text: String): List<TextChunk> {
        val chunks = mutableListOf<TextChunk>()
        var startIndex = 0
        var chunkId = 0
        
        while (startIndex < text.length) {
            val endIndex = min(startIndex + CHUNK_SIZE, text.length)
            val chunkText = text.substring(startIndex, endIndex).trim()
            
            if (chunkText.isNotEmpty()) {
                chunks.add(
                    TextChunk(
                        id = chunkId++,
                        content = chunkText,
                        startIndex = startIndex,
                        endIndex = endIndex
                    )
                )
            }
            
            // Move to next chunk with overlap
            startIndex += CHUNK_SIZE - CHUNK_OVERLAP
        }
        
        Log.d(TAG, "📝 Created ${chunks.size} chunks from ${text.length} characters")
        return chunks
    }
    
    /**
     * Find relevant chunks for a user query using simple keyword matching
     */
    private fun findRelevantChunks(query: String): List<TextChunk> {
        if (!isInitialized || documentChunks.isEmpty()) {
            Log.w(TAG, "⚠️ RAG not initialized or no chunks available")
            return emptyList()
        }
        
        val queryWords = query.lowercase()
            .split("\\s+".toRegex())
            .filter { it.length > 2 } // Filter out short words
        
        if (queryWords.isEmpty()) {
            return emptyList()
        }
        
        // Score chunks based on keyword matches
        val scoredChunks = documentChunks.map { chunk ->
            val chunkLower = chunk.content.lowercase()
            val score = queryWords.sumOf { word ->
                // Count occurrences of each query word in the chunk
                val regex = "\\b$word\\b".toRegex()
                regex.findAll(chunkLower).count()
            }
            
            Pair(chunk, score)
        }
        
        // Return top scoring chunks
        val relevantChunks = scoredChunks
            .filter { it.second > 0 } // Only chunks with matches
            .sortedByDescending { it.second } // Sort by relevance score
            .take(MAX_RELEVANT_CHUNKS) // Take top chunks
            .map { it.first }
        
        Log.d(TAG, "🔍 Found ${relevantChunks.size} relevant chunks for query: '$query'")
        relevantChunks.forEachIndexed { index, chunk ->
            Log.d(TAG, "📋 Chunk ${index + 1}: ${chunk.content.take(100)}...")
        }
        
        return relevantChunks
    }
    
    /**
     * Enhance user query with relevant context from the PDF
     */
    suspend fun enhanceQuery(userQuery: String): RagResult = withContext(Dispatchers.IO) {
        if (!isInitialized) {
            Log.w(TAG, "⚠️ RAG not initialized, returning original query")
            return@withContext RagResult(
                enhancedQuery = userQuery,
                relevantChunks = emptyList(),
                originalQuery = userQuery
            )
        }
        
        Log.d(TAG, "🚀 Enhancing query: '$userQuery'")
        
        // Find relevant chunks
        val relevantChunks = findRelevantChunks(userQuery)
        
        if (relevantChunks.isEmpty()) {
            Log.d(TAG, "📝 No relevant context found, using original query")
            return@withContext RagResult(
                enhancedQuery = userQuery,
                relevantChunks = emptyList(),
                originalQuery = userQuery
            )
        }
        
        // Build enhanced query with context using a more natural prompt format
        val contextBuilder = StringBuilder()
        
        // Add context in a more natural way
        contextBuilder.append("You are a helpful AI assistant with access to a knowledge base. ")
        contextBuilder.append("Use the following relevant information to answer the user's question. ")
        contextBuilder.append("Only provide the direct answer without mentioning the context or knowledge base.\n\n")
        
        contextBuilder.append("Relevant Information:\n")
        relevantChunks.forEach { chunk ->
            contextBuilder.append("${chunk.content}\n")
        }
        
        contextBuilder.append("\nQuestion: $userQuery\n")
        contextBuilder.append("Answer:")
        
        val enhancedQuery = contextBuilder.toString()
        
        Log.d(TAG, "✅ Enhanced query with ${relevantChunks.size} context chunks")
        Log.d(TAG, "📄 Enhanced query length: ${enhancedQuery.length} characters")
        
        return@withContext RagResult(
            enhancedQuery = enhancedQuery,
            relevantChunks = relevantChunks,
            originalQuery = userQuery
        )
    }
    
    /**
     * Get information about the loaded document
     */
    fun getDocumentInfo(): Map<String, Any> {
        return mapOf(
            "initialized" to isInitialized,
            "chunkCount" to documentChunks.size,
            "totalCharacters" to documentChunks.sumOf { it.content.length }
        )
    }
    
    /**
     * Check if RAG is ready to use
     */
    fun isReady(): Boolean = isInitialized && documentChunks.isNotEmpty()
    
    /**
     * Clean up LLM response to remove any context references
     */
    fun cleanResponse(response: String): String {
        var cleanedResponse = response
        
        // Remove common context references that might leak through
        val contextPatterns = listOf(
            "Based on the following context",
            "According to the context",
            "The context provides",
            "From the given context",
            "Context 1:",
            "Context 2:",
            "Context 3:",
            "User Question:",
            "Please answer the question",
            "knowledge base",
            "relevant information"
        )
        
        contextPatterns.forEach { pattern ->
            cleanedResponse = cleanedResponse.replace(pattern, "", ignoreCase = true)
        }
        
        // Remove multiple newlines and trim
        cleanedResponse = cleanedResponse
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
        
        // Remove leading "Answer:" if present
        if (cleanedResponse.startsWith("Answer:", ignoreCase = true)) {
            cleanedResponse = cleanedResponse.removePrefix("Answer:").trim()
        }
        
        return cleanedResponse
    }
}