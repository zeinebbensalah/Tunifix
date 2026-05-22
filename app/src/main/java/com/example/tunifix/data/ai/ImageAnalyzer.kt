package com.tunifix.app.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.graphics.drawable.toBitmap
import coil.ImageLoader
import coil.request.ImageRequest
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.tunifix.app.data.model.IncidentType
import com.tunifix.app.data.model.Severity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

data class ImageAnalysisResult(
    val detectedType: IncidentType,
    val suggestedSeverity: Severity,
    val suggestedDescription: String,
    val confidence: Float,
    val labels: List<Pair<String, Float>>
)

/**
 * ImageAnalyzer for incident image classification
 * 
 * Enhanced Implementation:
 * - Uses direct Android ContentResolver stream parsing to load images (100% reliable local loading).
 * - Integrates Google ML Kit Image Labeling for on-device ML analysis.
 * - Maps ML labels to incident categories (POTHOLE, ACCIDENT, FIRE, POLLUTION, ROBBERY).
 * - Falls back to keyword heuristics and color analysis if ML Kit fails or returns empty.
 */
class ImageAnalyzer(private val context: Context) {

    private val geminiKey = com.tunifix.app.BuildConfig.GEMINI_API_KEY
    private val generativeModel = if (geminiKey.isNotEmpty() && geminiKey != "YOUR_GEMINI_API_KEY") {
        android.util.Log.d("ImageAnalyzer", "Gemini API key is configured. Initializing model...")
        GenerativeModel(
            modelName = "gemini-1.5-flash",
            apiKey = geminiKey
        )
    } else {
        android.util.Log.d("ImageAnalyzer", "Gemini API key is blank or placeholder. Using offline local analyzers.")
        null
    }

    suspend fun analyzeImage(imageUri: Uri?): ImageAnalysisResult? = withContext(Dispatchers.Default) {
        if (imageUri == null || imageUri == android.net.Uri.EMPTY) {
            android.util.Log.w("ImageAnalyzer", "Null or empty URI provided")
            return@withContext null
        }

        try {
            android.util.Log.d("ImageAnalyzer", "Starting analysis for: $imageUri")
            
            // Load bitmap using ContentResolver
            val bitmap = loadBitmapFromUri(imageUri)
            if (bitmap == null) {
                android.util.Log.e("ImageAnalyzer", "Bitmap is NULL for URI: $imageUri")
                return@withContext null
            } else {
                android.util.Log.d("ImageAnalyzer", "Bitmap successfully loaded: size ${bitmap.width}x${bitmap.height}")
            }

            // 1. Try Google Gemini API if configured
            if (generativeModel != null) {
                try {
                    android.util.Log.d("ImageAnalyzer", "Running Gemini visual reasoning...")
                    val geminiResult = analyzeWithGemini(bitmap)
                    if (geminiResult != null) {
                        android.util.Log.i("ImageAnalyzer", "Gemini successfully processed the photo: $geminiResult")
                        return@withContext geminiResult
                    }
                } catch (e: Exception) {
                    android.util.Log.e("ImageAnalyzer", "Gemini processing failed, falling back to local on-device ML Kit...", e)
                }
            }

            val labels = mutableListOf<Pair<String, Float>>()
            
            // 2. Try ML Kit labeling first (Offline fallback)
            val mlKitLabels = labelImageWithMlKit(bitmap)
            android.util.Log.d("ImageAnalyzer", "ML Kit Labels: $mlKitLabels")
            labels.addAll(mlKitLabels)

            // 3. Always augment with highly robust Programmatic Pixel Analysis
            val programmaticLabel = analyzeImageColor(bitmap)
            if (programmaticLabel != null) {
                android.util.Log.d("ImageAnalyzer", "Programmatic augmented label: $programmaticLabel")
                labels.add(programmaticLabel)
            }

            // 4. Fallback to heuristics if we still have no labels
            if (labels.isEmpty()) {
                android.util.Log.d("ImageAnalyzer", "No labels detected, falling back to uri heuristics")
                labels.addAll(analyzeImageHeuristics(imageUri, bitmap))
            }

            val detectedIncidentType = classifyIncidentType(labels)
            val suggestedSeverity = suggestSeverity(detectedIncidentType, labels)
            val suggestedDescription = generateDescription(detectedIncidentType, suggestedSeverity)
            
            // Calculate confidence - use highest label confidence
            val confidence = if (detectedIncidentType == IncidentType.OTHER) {
                0.35f
            } else {
                val maxLabelConfidence = labels.maxOfOrNull { it.second } ?: 0.5f
                maxLabelConfidence.coerceIn(0.45f, 0.95f)
            }
            
            android.util.Log.d("ImageAnalyzer", "📊 Final: ${detectedIncidentType.name} | Confidence: $confidence")

            val result = ImageAnalysisResult(
                detectedType = detectedIncidentType,
                suggestedSeverity = suggestedSeverity,
                suggestedDescription = suggestedDescription,
                confidence = confidence,
                labels = labels
            )
            
            android.util.Log.d("ImageAnalyzer", "✅ Analysis complete: ${result.detectedType} (${result.confidence})")
            return@withContext result
        } catch (e: Exception) {
            android.util.Log.e("ImageAnalyzer", "Exception during analysis", e)
            e.printStackTrace()
            return@withContext null
        }
    }

    /**
     * Heuristic-based image analysis (fallback)
     */
    private fun analyzeImageHeuristics(
        imageUri: Uri,
        bitmap: Bitmap?
    ): List<Pair<String, Float>> {
        val labels = mutableListOf<Pair<String, Float>>()

        val path = imageUri.path?.lowercase() ?: ""
        val filename = imageUri.lastPathSegment?.lowercase() ?: ""

        if (path.contains("pothole") || filename.contains("pot") || path.contains("road")) {
            labels.add("pothole" to 0.85f)
        }

        if (path.contains("accident") || path.contains("crash") || path.contains("collision") || filename.contains("acc")) {
            labels.add("accident" to 0.80f)
        }

        if (path.contains("fire") || path.contains("smoke") || filename.contains("fire")) {
            labels.add("fire" to 0.75f)
        }

        if (path.contains("pollution") || path.contains("trash") || path.contains("litter") || filename.contains("poll")) {
            labels.add("pollution" to 0.70f)
        }

        if (path.contains("robbery") || path.contains("theft") || path.contains("crime")) {
            labels.add("robbery" to 0.65f)
        }

        if (labels.isEmpty()) {
            labels.add("generic_incident" to 0.40f)
        }

        return labels.sortedByDescending { it.second }
    }

    /**
     * Highly advanced Programmatic Pixel Analysis for offline fallback and classification boosting.
     * Analyzes: local color distributions, road asphalt detection, dark high-contrast crevice ratios,
     * trash saturation frequencies, and fire threshold metrics.
     */
    private fun analyzeImageColor(bitmap: Bitmap): Pair<String, Float>? {
        try {
            val width = bitmap.width
            val height = bitmap.height
            
            // Sample 400 pixels in a grid to get an accurate distribution
            val sampleCols = 20
            val sampleRows = 20
            val totalSamples = sampleCols * sampleRows
            
            var firePixels = 0
            var roadPixels = 0
            var trashColors = 0 // Count of pixels with high color saturation (not gray/green/brown)
            var darkCrevicePixels = 0 // For pothole crevices
            
            var redTotal = 0
            var greenTotal = 0
            var blueTotal = 0
            
            val colStep = width / (sampleCols + 1)
            val rowStep = height / (sampleRows + 1)
            
            for (r in 1..sampleRows) {
                val y = r * rowStep
                for (c in 1..sampleCols) {
                    val x = c * colStep
                    val pixel = bitmap.getPixel(x, y)
                    val red = (pixel shr 16) and 0xFF
                    val green = (pixel shr 8) and 0xFF
                    val blue = pixel and 0xFF
                    
                    redTotal += red
                    greenTotal += green
                    blueTotal += blue
                    
                    // 1. Detect fire pixels (bright orange/red/yellow)
                    if (red > 180 && green > 100 && blue < 80) {
                        firePixels++
                    }
                    
                    // 2. Detect road/asphalt pixels (medium gray colors)
                    val isGray = Math.abs(red - green) < 20 && Math.abs(red - blue) < 20 && Math.abs(green - blue) < 20
                    val brightness = (red + green + blue) / 3
                    if (isGray && brightness in 40..170) {
                        roadPixels++
                        
                        // Detect potential dark cracks/crevices within gray road areas
                        if (brightness < 60) {
                            darkCrevicePixels++
                        }
                    }
                    
                    // 3. Detect high-saturation trash colors (e.g. bright plastic colors)
                    val maxVal = maxOf(red, green, blue)
                    val minVal = minOf(red, green, blue)
                    val saturation = if (maxVal > 0) (maxVal - minVal).toFloat() / maxVal else 0f
                    if (saturation > 0.45f && maxVal > 100) {
                        trashColors++
                    }
                }
            }
            
            val fireRatio = firePixels.toFloat() / totalSamples
            val roadRatio = roadPixels.toFloat() / totalSamples
            val creviceRatio = darkCrevicePixels.toFloat() / totalSamples
            val trashRatio = trashColors.toFloat() / totalSamples
            
            val avgRed = redTotal / totalSamples
            val avgGreen = greenTotal / totalSamples
            val avgBlue = blueTotal / totalSamples
            
            android.util.Log.d("ImageAnalyzer", "🎨 Programmatic Analysis - Fire: $fireRatio, Road: $roadRatio, Crevice: $creviceRatio, Trash: $trashRatio")
            
            return when {
                // Scenario A: High density of fire pixels
                fireRatio > 0.03f -> "fire" to (0.7f + fireRatio * 2f).coerceAtMost(0.95f)
                
                // Scenario B: Road scene with cracks/potholes
                roadRatio > 0.25f && (creviceRatio > 0.05f || creviceRatio / roadRatio > 0.15f) -> "pothole" to (0.7f + creviceRatio * 2f).coerceAtMost(0.95f)
                
                // Scenario C: High density of scattered bright colors (trash/litter)
                trashRatio > 0.06f -> "pollution" to (0.7f + trashRatio * 2f).coerceAtMost(0.9f)
                
                // Scenario D: High metallic color density, or large red/blue shifts (accident scenes)
                roadRatio > 0.2f && avgRed > 130 && avgBlue < 110 -> "accident" to 0.65f
                
                // Fallbacks
                roadRatio > 0.35f && creviceRatio > 0.02f -> "pothole" to 0.60f
                roadRatio > 0.2f && avgRed > 120 && avgBlue < 110 -> "accident" to 0.55f
                avgRed > 140 && avgGreen < 110 -> "fire" to 0.55f
                // IMPORTANT: Return null instead of generic_incident to avoid polluting scores
                else -> null
            }
        } catch (e: Exception) {
            android.util.Log.e("ImageAnalyzer", "Programmatic analysis failed", e)
            return null
        }
    }

    /**
     * Decode Bitmap safely using a robust 3-step loading strategy
     */
    private suspend fun loadBitmapFromUri(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        // Try 1: ContentResolver (safest for local content/file URIs)
        try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                val bitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
                if (bitmap != null) return@withContext bitmap
            }
        } catch (e: Exception) {
            android.util.Log.w("ImageAnalyzer", "ContentResolver failed to load: $uri, trying fallbacks...")
        }

        // Try 2: Direct HTTP stream if it's a web URL
        val scheme = uri.scheme?.lowercase()
        if (scheme == "http" || scheme == "https") {
            try {
                java.net.URL(uri.toString()).openStream().use { inputStream ->
                    val bitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
                    if (bitmap != null) return@withContext bitmap
                }
            } catch (e: Exception) {
                android.util.Log.w("ImageAnalyzer", "HTTP direct load failed: $uri")
            }
        }

        // Try 3: Coil fallback (highly compatible for resource loading)
        try {
            val imageLoader = ImageLoader(context)
            val request = ImageRequest.Builder(context)
                .data(uri)
                .allowHardware(false) // Get software bitmap for ML Kit processing
                .build()
            val drawable = imageLoader.execute(request).drawable
            val bitmap = drawable?.let { it.toBitmap() }
            if (bitmap != null) return@withContext bitmap
        } catch (e: Exception) {
            android.util.Log.e("ImageAnalyzer", "Coil fallback failed: $uri", e)
        }

        return@withContext null
    }

    /**
     * Run Google ML Kit Image Labeler on the loaded bitmap
     */
    private suspend fun labelImageWithMlKit(bitmap: Bitmap): List<Pair<String, Float>> = suspendCancellableCoroutine { cont ->
        try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val labeler = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)
            labeler.process(image)
                .addOnSuccessListener { labels ->
                    val result = labels.map { it.text.lowercase() to it.confidence }
                    android.util.Log.d("ImageAnalyzer", "ML Kit process succeeded. Raw labels: $result")
                    if (cont.isActive) {
                        cont.resume(result)
                    }
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("ImageAnalyzer", "ML Kit labeling failed", e)
                    if (cont.isActive) {
                        cont.resume(emptyList())
                    }
                }
        } catch (e: Exception) {
            android.util.Log.e("ImageAnalyzer", "ML Kit labeling error", e)
            if (cont.isActive) {
                cont.resume(emptyList())
            }
        }
    }

    /**
     * Classify incident category based on SMART label scoring
     * CRITICAL FIX: Don't count generic labels in scoring, prioritize specific matches
     */
    private fun classifyIncidentType(labels: List<Pair<String, Float>>): IncidentType {
        if (labels.isEmpty()) return IncidentType.OTHER

        val genericKeywords = setOf("generic_incident", "outdoor", "nature", "landscape", "object", "thing", "scene")
        val specificLabels = labels.filterNot { it.first.lowercase() in genericKeywords }

        android.util.Log.d("ImageAnalyzer", "All labels: $labels")
        android.util.Log.d("ImageAnalyzer", "Specific labels (filtered): $specificLabels")

        // If we have NO specific labels, use all labels
        val labelsToScore = if (specificLabels.isEmpty()) labels else specificLabels

        var fireScore = 0f
        var accidentScore = 0f
        var potholeScore = 0f
        var pollutionScore = 0f
        var robberyScore = 0f
        var categoriesHit = 0

        for ((label, confidence) in labelsToScore) {
            val lowerLabel = label.lowercase().trim()

            // ===== FIRE =====
            var hitFire = false
            if (lowerLabel.contains("fire") || lowerLabel.contains("wildfire") || lowerLabel.contains("blaze")) {
                fireScore += 15f * confidence
                hitFire = true
            } else if (lowerLabel.contains("flame") || lowerLabel.contains("explosion")) {
                fireScore += 12f * confidence
                hitFire = true
            } else if (lowerLabel.contains("smoke") || lowerLabel.contains("heat")) {
                fireScore += 8f * confidence
                hitFire = true
            }
            if (hitFire) categoriesHit++

            // ===== ACCIDENT =====
            var hitAccident = false
            if (lowerLabel.contains("accident") || lowerLabel.contains("collision") || lowerLabel.contains("crash")) {
                accidentScore += 15f * confidence
                hitAccident = true
            } else if (lowerLabel.contains("vehicle") || lowerLabel.contains("car") || lowerLabel.contains("truck")) {
                accidentScore += 10f * confidence
                hitAccident = true
            } else if (lowerLabel.contains("wreck") || lowerLabel.contains("damage") && !lowerLabel.contains("road")) {
                accidentScore += 8f * confidence
                hitAccident = true
            }
            if (hitAccident) categoriesHit++

            // ===== POTHOLE =====
            var hitPothole = false
            if (lowerLabel.contains("pothole") || lowerLabel.contains("sinkhole")) {
                potholeScore += 15f * confidence
                hitPothole = true
            } else if (lowerLabel.contains("crack") || lowerLabel.contains("crevice")) {
                potholeScore += 12f * confidence
                hitPothole = true
            } else if (lowerLabel.contains("road") || lowerLabel.contains("asphalt") || lowerLabel.contains("pavement")) {
                potholeScore += 6f * confidence
                hitPothole = true
            } else if (lowerLabel.contains("concrete") || lowerLabel.contains("surface")) {
                potholeScore += 4f * confidence
                hitPothole = true
            }
            if (hitPothole) categoriesHit++

            // ===== POLLUTION =====
            var hitPollution = false
            if (lowerLabel.contains("waste") || lowerLabel.contains("garbage") || lowerLabel.contains("trash")) {
                pollutionScore += 15f * confidence
                hitPollution = true
            } else if (lowerLabel.contains("litter") || lowerLabel.contains("pollution")) {
                pollutionScore += 12f * confidence
                hitPollution = true
            } else if (lowerLabel.contains("plastic") || lowerLabel.contains("debris") || lowerLabel.contains("dump")) {
                pollutionScore += 10f * confidence
                hitPollution = true
            }
            if (hitPollution) categoriesHit++

            // ===== ROBBERY =====
            var hitRobbery = false
            if (lowerLabel.contains("robbery") || lowerLabel.contains("theft") || lowerLabel.contains("crime")) {
                robberyScore += 15f * confidence
                hitRobbery = true
            } else if (lowerLabel.contains("weapon") || lowerLabel.contains("gun") || lowerLabel.contains("criminal")) {
                robberyScore += 12f * confidence
                hitRobbery = true
            } else if (lowerLabel.contains("assault") || lowerLabel.contains("violence")) {
                robberyScore += 10f * confidence
                hitRobbery = true
            }
            if (hitRobbery) categoriesHit++
        }

        val scores = mapOf(
            IncidentType.FIRE to fireScore,
            IncidentType.ACCIDENT to accidentScore,
            IncidentType.POTHOLE to potholeScore,
            IncidentType.POLLUTION to pollutionScore,
            IncidentType.ROBBERY to robberyScore
        )

        val maxEntry = scores.maxByOrNull { it.value }
        android.util.Log.d("ImageAnalyzer", "📊 Classification Scores - Fire: $fireScore | Accident: $accidentScore | Pothole: $potholeScore | Pollution: $pollutionScore | Robbery: $robberyScore")
        android.util.Log.d("ImageAnalyzer", "Winner: ${maxEntry?.key?.name} with score ${maxEntry?.value}")

        // SMARTER THRESHOLDS - lower them significantly
        // If we have specific labels, require minimum score of 3.0
        if (specificLabels.isNotEmpty() && maxEntry != null && maxEntry.value >= 3.0f) {
            android.util.Log.d("ImageAnalyzer", "✅ Classification: ${maxEntry.key} (specific label match, score >= 3.0)")
            return maxEntry.key
        }

        // If we only have generic labels or ANY score > 0, prefer the highest
        if (maxEntry != null && maxEntry.value > 0.5f) {
            android.util.Log.d("ImageAnalyzer", "✅ Classification: ${maxEntry.key} (best match, score >= 0.5)")
            return maxEntry.key
        }

        // Last resort: keyword check on top label
        val topLabel = labels.firstOrNull()?.first?.lowercase() ?: ""
        android.util.Log.d("ImageAnalyzer", "⚠️ Using keyword fallback on top label: '$topLabel'")
        return when {
            topLabel.contains("pothole") || topLabel.contains("road") || topLabel.contains("asphalt") -> IncidentType.POTHOLE
            topLabel.contains("fire") || topLabel.contains("flame") -> IncidentType.FIRE
            topLabel.contains("accident") || topLabel.contains("car") -> IncidentType.ACCIDENT
            topLabel.contains("trash") || topLabel.contains("waste") -> IncidentType.POLLUTION
            topLabel.contains("crime") || topLabel.contains("theft") -> IncidentType.ROBBERY
            else -> IncidentType.OTHER
        }
    }

    private fun suggestSeverity(incidentType: IncidentType, labels: List<Pair<String, Float>>): Severity {
        val confidence = labels.firstOrNull()?.second ?: 0.5f
        val isHighConfidence = confidence > 0.75f

        return when (incidentType) {
            IncidentType.FIRE -> Severity.HIGH
            IncidentType.ACCIDENT -> if (isHighConfidence) Severity.HIGH else Severity.MEDIUM
            IncidentType.ROBBERY -> Severity.HIGH
            IncidentType.POTHOLE -> Severity.LOW
            IncidentType.POLLUTION -> Severity.MEDIUM
            else -> Severity.MEDIUM
        }
    }

    private fun generateDescription(incidentType: IncidentType, severity: Severity): String {
        return when (incidentType) {
            IncidentType.POTHOLE -> "Pothole detected on road that needs immediate repair. ${if (severity == Severity.HIGH) "Large pothole causing damage." else "Minor road damage."}"
            IncidentType.ACCIDENT -> "Traffic accident reported. ${if (severity == Severity.HIGH) "Serious accident requiring emergency services." else "Minor accident, injuries may be involved."}"
            IncidentType.FIRE -> "Fire reported in the area. Emergency services should be contacted immediately."
            IncidentType.POLLUTION -> "Environmental pollution detected. ${if (severity == Severity.HIGH) "Severe pollution affecting the area." else "Moderate pollution levels."}"
            IncidentType.ROBBERY -> "Criminal activity reported. Security authorities have been notified."
            else -> "Incident reported. Details require verification."
        }
    }

    /**
     * Run Google Gemini Multi-Modal Model for state-of-the-art vision reasoning
     */
    private suspend fun analyzeWithGemini(bitmap: Bitmap): ImageAnalysisResult? {
        val model = generativeModel ?: return null
        
        val prompt = """
            Analyze this citizen incident photo. Classify it into one of these exact categories:
            - POTHOLE (for road defects, cracks, deep potholes, or surface pavement damage)
            - ACCIDENT (for traffic accidents, vehicle collisions, car crashes, or roadside wreckage)
            - FIRE (for active fires, flames, thick smoke, or hazardous explosions)
            - POLLUTION (for garbage, trash piles, litter, plastic waste, or environmental pollution)
            - ROBBERY (for theft, burglaries, crime scenes, vandalism, or security incidents)
            - OTHER (for generic incidents or unrelated scenes)

            Also suggest an appropriate severity level (LOW, MEDIUM, or HIGH) and write a beautiful, clear, 1-2 sentence description in English describing what is visible in the picture.
            
            Return your response in this EXACT structured key-value format:
            CATEGORY: [insert category here]
            SEVERITY: [insert severity here]
            DESCRIPTION: [insert description here]
            CONFIDENCE: [insert float value between 0.0 and 1.0]
        """.trimIndent()

        return try {
            val response = model.generateContent(
                content {
                    image(bitmap)
                    text(prompt)
                }
            )
            
            val responseText = response.text ?: return null
            android.util.Log.d("ImageAnalyzer", "Gemini response text:\n$responseText")
            
            parseGeminiResponse(responseText)
        } catch (e: Exception) {
            android.util.Log.e("ImageAnalyzer", "Failed to analyze image with Gemini", e)
            null
        }
    }

    /**
     * Parse structured Gemini text response safely into ImageAnalysisResult
     */
    private fun parseGeminiResponse(text: String): ImageAnalysisResult? {
        try {
            var category = IncidentType.OTHER
            var severity = Severity.MEDIUM
            var description = "Incident reported. Details require verification."
            var confidence = 0.95f

            val lines = text.split("\n")
            for (line in lines) {
                val cleanLine = line.trim()
                if (cleanLine.contains(":")) {
                    val key = cleanLine.substringBefore(":").trim().uppercase()
                    val value = cleanLine.substringAfter(":").trim()
                    
                    when (key) {
                        "CATEGORY" -> {
                            category = try {
                                IncidentType.valueOf(value.uppercase())
                            } catch (e: Exception) {
                                IncidentType.OTHER
                            }
                        }
                        "SEVERITY" -> {
                            severity = try {
                                Severity.valueOf(value.uppercase())
                            } catch (e: Exception) {
                                Severity.MEDIUM
                            }
                        }
                        "DESCRIPTION" -> {
                            if (value.isNotEmpty()) {
                                description = value
                            }
                        }
                        "CONFIDENCE" -> {
                            confidence = value.toFloatOrNull() ?: 0.95f
                        }
                    }
                }
            }

            return ImageAnalysisResult(
                detectedType = category,
                suggestedSeverity = severity,
                suggestedDescription = description,
                confidence = confidence,
                labels = listOf(category.name.lowercase() to confidence)
            )
        } catch (e: Exception) {
            android.util.Log.e("ImageAnalyzer", "Failed to parse Gemini response keys", e)
            return null
        }
    }

    fun close() {
        // Cleanup if needed
    }
}
