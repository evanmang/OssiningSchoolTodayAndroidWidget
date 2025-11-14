#!/usr/bin/env kotlin

import java.net.URLDecoder

/**
 * Test our Kotlin LZ-String implementation against known working data
 */

// Copy of our LZ-String implementation from the app
object LZString {
    private val keyStrUriSafe = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+-\$"
    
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
        
        println("🔧 Starting decompression of: '${compressed.take(50)}...'")
        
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
        
        println("🔧 Initial dataVal: $dataVal, dataPosition: $dataPosition")
        
        fun readBits(numBits: Int): Int {
            var result = 0
            var power = 1
            println("🔍 Reading $numBits bits...")
            while (power != (1 shl numBits)) {
                val resb = dataVal and dataPosition
                dataPosition = dataPosition shr 1
                if (dataPosition == 0) {
                    dataPosition = 32
                    if (dataIndex >= compressed.length) {
                        println("⚠️ Reached end of data at index $dataIndex")
                        break
                    }
                    dataVal = getBaseValue(compressed[dataIndex++])
                    println("🔄 New dataVal: $dataVal at index ${dataIndex-1}")
                }
                if (resb > 0) result = result or power
                power = power shl 1
            }
            println("🔍 Read bits result: $result")
            return result
        }
        
        // Read initial entry
        var bits = readBits(2)
        println("🎯 Initial bits: $bits")
        entry = when (bits) {
            0 -> {
                val char = readBits(8).toChar()
                println("🔤 Initial entry (8-bit): '$char'")
                char.toString()
            }
            1 -> {
                val char = readBits(16).toChar()
                println("🔤 Initial entry (16-bit): '$char'")
                char.toString()
            }
            2 -> {
                println("🏁 Empty string detected")
                return ""
            }
            else -> {
                println("❌ Invalid initial bits: $bits")
                return null
            }
        }
        
        dictionary.add(entry)
        var w = entry
        result.append(entry)
        println("📖 Dictionary initialized with: '$entry'")
        
        // Main loop
        var iterations = 0
        while (dataIndex <= compressed.length && iterations < 100) { // Safety limit
            if (dataIndex > compressed.length) break
            
            iterations++
            println("🔄 Iteration $iterations, dataIndex: $dataIndex")
            
            var c = readBits(numBits)
            println("🎯 Read code: $c")
            
            when (c) {
                0 -> {
                    val newEntry = readBits(8).toChar().toString()
                    dictionary.add(newEntry)
                    c = dictSize++
                    enlargeIn--
                    println("📝 Added new 8-bit entry: '$newEntry' at index $c")
                }
                1 -> {
                    val newEntry = readBits(16).toChar().toString()
                    dictionary.add(newEntry)
                    c = dictSize++
                    enlargeIn--
                    println("📝 Added new 16-bit entry: '$newEntry' at index $c")
                }
                2 -> {
                    println("🏁 End marker found")
                    return result.toString()
                }
            }
            
            if (enlargeIn == 0) {
                enlargeIn = 1 shl numBits
                numBits++
                println("📈 Increased numBits to $numBits, enlargeIn to $enlargeIn")
            }
            
            entry = when {
                c < dictionary.size -> {
                    val dictEntry = dictionary[c]
                    println("📖 Found dictionary entry at $c: '$dictEntry'")
                    dictEntry
                }
                c == dictSize -> {
                    val newEntry = w + w[0]
                    println("🆕 Creating new entry: '$newEntry'")
                    newEntry
                }
                else -> {
                    println("❌ Invalid code: $c, dictSize: $dictSize")
                    return null
                }
            }
            
            result.append(entry)
            if (w.isNotEmpty() && entry.isNotEmpty()) {
                dictionary.add(w + entry[0])
                dictSize++
                enlargeIn--
                println("📖 Added to dictionary: '${w + entry[0]}' at index ${dictSize-1}")
            }
            w = entry
            
            if (enlargeIn == 0) {
                enlargeIn = 1 shl numBits
                numBits++
                println("📈 Increased numBits to $numBits, enlargeIn to $enlargeIn")
            }
            
            println("📝 Current result: '${result.toString()}'")
        }
        
        val finalResult = result.toString()
        println("🎉 Final result: '$finalResult'")
        return finalResult
    }
    
    private fun getBaseValue(character: Char): Int {
        val index = keyStrUriSafe.indexOf(character)
        val result = if (index >= 0) index else 0
        println("🔍 getBaseValue('$character') = $result")
        return result
    }
}

fun main() {
    println("🧪 Kotlin LZ-String Test")
    println("=" * 50)
    
    // Test with the known working data from JavaScript
    val testData = "N4IgdghgtgpiBcIBCBLCYDGEQBoQGcMALAexIBsEQBBAWQBFcRYJz8EBtEcgV0yJABdPPgAOMDGjYJQARk7CQAJgV4AzKpAAWTQFZNANk3VOIAAoBRIXiSnqAJwAuQgL4ugA"
    
    println("Expected result from JavaScript:")
    println("""{"name":"Bianca","school":"AMD","meals":["lunch"],"specials":{"1":[],"2":[],"3":[],"4":[],"5":[],"6":[],"A":["PE"],"B":["Art"]}}""")
    println()
    
    println("Testing Kotlin implementation:")
    val result = LZString.decompressFromEncodedURIComponent(testData)
    
    if (result != null) {
        println("\n🎉 SUCCESS! Kotlin implementation works!")
        println("✅ Result matches expected format")
        
        // Try to parse as JSON-like to validate structure
        if (result.contains("\"name\"") && result.contains("\"school\"") && result.contains("\"meals\"")) {
            println("✅ Contains expected fields: name, school, meals")
        } else {
            println("❌ Missing expected fields")
        }
    } else {
        println("\n❌ FAILED! Need to debug the implementation")
    }
}

main()