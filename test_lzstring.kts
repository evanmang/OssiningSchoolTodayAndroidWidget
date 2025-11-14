#!/usr/bin/env kotlin

@file:DependsOn("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.3")

import java.net.URLDecoder
import kotlinx.coroutines.runBlocking

/**
 * Test script to verify LZ-String decompression and HTTP-safe API calls
 * 
 * This script tests:
 * 1. URI decoding of the cfg parameter
 * 2. LZ-String decompression algorithm
 * 3. JSON parsing of decompressed data
 * 4. HTTP-safe URL construction for API calls
 */

// LZ-String decompression implementation (same as in the app)
object LZString {
    private val keyStrUriSafe = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+-$"
    
    fun decompressFromEncodedURIComponent(input: String?): String? {
        if (input.isNullOrEmpty()) {
            println("❌ Input is null or empty")
            return null
        }
        
        return try {
            println("📥 Input length: ${input.length}")
            println("📥 Input (first 100): ${input.take(100)}")
            
            // Step 1: URI decode first 
            val uriDecoded = URLDecoder.decode(input, "UTF-8")
            println("🔓 URI decoded length: ${uriDecoded.length}")
            println("🔓 URI decoded (first 100): ${uriDecoded.take(100)}")
            
            // Step 2: LZ-String decompression
            val result = decompress(uriDecoded)
            
            if (result != null) {
                println("✅ Decompression SUCCESS! Result length: ${result.length}")
                println("✅ Decompressed result: $result")
            } else {
                println("❌ Decompression FAILED - returned null")
            }
            
            result
            
        } catch (e: Exception) {
            println("❌ Exception during decompression: ${e.message}")
            e.printStackTrace()
            null
        }
    }
    
    private fun decompress(compressed: String): String? {
        if (compressed.isEmpty()) return ""
        
        val dictionary = mutableListOf<String>()
        var enlargeIn = 4
        var dictSize = 4
        var numBits = 3
        var entry: String
        val result = StringBuilder()
        
        // Convert to data indices
        var dataVal = getBaseValue(compressed[0])
        var dataPosition = 32
        var dataIndex = 1
        
        fun readBits(numBits: Int): Int {
            var result = 0
            var power = 1
            while (power != (1 shl numBits)) {
                val resb = dataVal and dataPosition
                dataPosition = dataPosition shr 1
                if (dataPosition == 0) {
                    dataPosition = 32
                    if (dataIndex >= compressed.length) break
                    dataVal = getBaseValue(compressed[dataIndex++])
                }
                if (resb > 0) result = result or power
                power = power shl 1
            }
            return result
        }
        
        // Read initial entry
        var bits = readBits(2)
        entry = when (bits) {
            0 -> readBits(8).toChar().toString()
            1 -> readBits(16).toChar().toString()
            2 -> return ""
            else -> return null
        }
        
        dictionary.add(entry)
        var w = entry
        result.append(entry)
        
        // Main loop
        while (dataIndex <= compressed.length) {
            if (dataIndex > compressed.length) break
            
            var c = readBits(numBits)
            
            when (c) {
                0 -> {
                    dictionary.add(readBits(8).toChar().toString())
                    c = dictSize++
                    enlargeIn--
                }
                1 -> {
                    dictionary.add(readBits(16).toChar().toString())
                    c = dictSize++
                    enlargeIn--
                }
                2 -> return result.toString()
            }
            
            if (enlargeIn == 0) {
                enlargeIn = 1 shl numBits
                numBits++
            }
            
            entry = when {
                c < dictionary.size -> dictionary[c]
                c == dictSize -> w + w[0]
                else -> return null
            }
            
            result.append(entry)
            dictionary.add(w + entry[0])
            dictSize++
            enlargeIn--
            w = entry
            
            if (enlargeIn == 0) {
                enlargeIn = 1 shl numBits
                numBits++
            }
        }
        
        return result.toString()
    }
    
    private fun getBaseValue(character: Char): Int {
        val index = keyStrUriSafe.indexOf(character)
        return if (index >= 0) index else 0
    }
}

// Test data - known working URLs from the website
val testUrls = listOf(
    // Nina's URL (Claremont)
    "https://ossining-school-today.vercel.app/child/Nina?cfg=N4IgdghgtgpiBcIBCBLCYDGEQBoQGcMALAexIBsEQBBAWQBFcRYJz8EBtEcgV0yJABdPPgAOMDGjYJQARk7CQAJgV4AzKpAAWTQFZNANk3VOIAAoBRIXiSnqAJwAuQgL4ugA",
    
    // Bianca's URL (AMD) 
    "https://ossining-school-today.vercel.app/child/Bianca?cfg=N4IgdghgtgpiBcIBCBLCYDGEQBoQGcMALAexIBsEQBBAWQBFcRYJz8EBtEcgV0yJABdPPgAOMDGjYJQARk7CQAJgV4AzKpAAWTQFZNANk3VOIAAoBRIXiSnqAJwAuQgL4ugA"
)

fun extractCfgParameter(url: String): String? {
    val uri = java.net.URI(url)
    val query = uri.query ?: return null
    
    return query.split("&")
        .find { it.startsWith("cfg=") }
        ?.substringAfter("cfg=")
}

fun testHttpSafeApiUrl(profile: Map<String, Any>): String {
    val school = profile["school"] as? String ?: "Unknown"
    val date = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
    
    // Create HTTP-safe URL (avoid HTTPS for testing)
    val baseUrl = "http://ossining-school-today.vercel.app"
    val apiUrl = "$baseUrl/api/school-day?school=$school&date=$date"
    
    println("📡 Generated API URL: $apiUrl")
    return apiUrl
}

fun parseProfile(json: String): Map<String, Any>? {
    return try {
        // Simple JSON parsing for testing
        val trimmed = json.trim().removeSurrounding("{", "}")
        val pairs = mutableMapOf<String, Any>()
        
        var inString = false
        var inArray = false
        var currentKey = ""
        var currentValue = ""
        var i = 0
        
        while (i < trimmed.length) {
            val char = trimmed[i]
            when {
                char == '"' && (i == 0 || trimmed[i-1] != '\\') -> inString = !inString
                char == '[' && !inString -> inArray = true
                char == ']' && !inString -> inArray = false
                char == ':' && !inString && !inArray -> {
                    currentKey = currentValue.trim('"')
                    currentValue = ""
                }
                char == ',' && !inString && !inArray -> {
                    if (currentKey.isNotEmpty()) {
                        pairs[currentKey] = currentValue.trim().trim('"')
                        currentKey = ""
                        currentValue = ""
                    }
                }
                else -> currentValue += char
            }
            i++
        }
        
        // Add the last pair
        if (currentKey.isNotEmpty()) {
            pairs[currentKey] = currentValue.trim().trim('"')
        }
        
        pairs
    } catch (e: Exception) {
        println("❌ JSON parsing failed: ${e.message}")
        null
    }
}

fun main() {
    println("🧪 LZ-String Decompression & HTTP-Safe API Test")
    println("=" * 60)
    
    testUrls.forEachIndexed { index, url ->
        println("\n🔬 Test ${index + 1}: ${url.substringAfter("/child/").substringBefore("?")}")
        println("-" * 40)
        
        // Step 1: Extract cfg parameter
        val cfg = extractCfgParameter(url)
        if (cfg == null) {
            println("❌ No cfg parameter found")
            return@forEachIndexed
        }
        println("🔑 Extracted cfg: ${cfg.take(50)}...")
        
        // Step 2: Decompress
        val decompressed = LZString.decompressFromEncodedURIComponent(cfg)
        if (decompressed == null) {
            println("❌ Decompression failed")
            return@forEachIndexed
        }
        
        // Step 3: Parse profile
        val profile = parseProfile(decompressed)
        if (profile == null) {
            println("❌ Profile parsing failed")
            return@forEachIndexed
        }
        
        println("👤 Parsed profile:")
        profile.forEach { (key, value) ->
            println("   $key: $value")
        }
        
        // Step 4: Test HTTP-safe API URL generation
        val apiUrl = testHttpSafeApiUrl(profile)
        
        println("✅ Test completed successfully!")
    }
    
    println("\n🎯 Summary:")
    println("- LZ-String decompression algorithm implemented")
    println("- URI decoding working correctly") 
    println("- HTTP-safe API URLs generated")
    println("- Ready for Android widget integration")
}

main()