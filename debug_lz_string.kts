#!/usr/bin/env kotlin

import java.net.URLDecoder

/**
 * Standalone LZ-String debugging script
 * Test the decompression with the actual data from Bianca's URL
 */

object LZStringDebug {
    
    private const val KEY_STR_URI_SAFE = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+-\$"
    
    fun decompressFromEncodedURIComponent(compressed: String?): String? {
        if (compressed.isNullOrEmpty()) {
            println("Input is null or empty")
            return null
        }
        
        return try {
            println("Original input: ${compressed.take(50)}...")
            val decoded = URLDecoder.decode(compressed, "UTF-8")
            println("URL decoded: ${decoded.take(50)}...")
            println("URL decoded length: ${decoded.length}")
            
            // Check if it changed after URL decode
            if (decoded == compressed) {
                println("No URL decoding needed")
            } else {
                println("URL decoding changed the string")
            }
            
            val result = decompressFromBase64(decoded.replace(" ", "+"))
            println("Final result: ${result?.take(200) ?: "null"}")
            result
        } catch (e: Exception) {
            println("Error in decompressFromEncodedURIComponent: ${e.message}")
            e.printStackTrace()
            null
        }
    }
    
    private fun decompressFromBase64(compressed: String): String? {
        println("Decompressing from base64: ${compressed.take(50)}...")
        println("Length: ${compressed.length}")
        
        if (compressed.isEmpty()) {
            println("Compressed string is empty")
            return null
        }
        
        // Test character mapping
        println("Testing first 10 characters:")
        compressed.take(10).forEachIndexed { i, char ->
            val index = getBaseValue(KEY_STR_URI_SAFE, char)
            println("  char[$i] = '$char' -> index $index")
        }
        
        val result = decompress(compressed.length, 32) { index ->
            val char = compressed.getOrNull(index) ?: return@decompress null
            getBaseValue(KEY_STR_URI_SAFE, char)
        }
        
        println("Decompress result: ${result?.take(200) ?: "null"}")
        return result
    }
    
    private fun getBaseValue(alphabet: String, character: Char): Int? {
        val index = alphabet.indexOf(character)
        return if (index >= 0) index else null
    }
    
    private fun decompress(length: Int, resetValue: Int, getNextValue: (Int) -> Int?): String? {
        println("Starting decompress with length=$length, resetValue=$resetValue")
        
        val dictionary = mutableListOf<String>()
        var enlargeIn = 4
        var dictSize = 4
        var numBits = 3
        var entry: String
        val result = StringBuilder()
        
        var bits = 0
        var maxPower = 2
        var power = 1
        
        val data = Data()
        
        val firstValue = getNextValue(0)
        if (firstValue == null) {
            println("First value is null")
            return null
        }
        
        println("First value: $firstValue")
        data.`val` = firstValue
        data.position = resetValue
        data.index = 1
        
        for (i in 0..2) {
            dictionary.add(i.toChar().toString())
        }
        println("Initial dictionary: $dictionary")
        
        while (power != maxPower) {
            val resb = data.`val` and data.position
            data.position = data.position shr 1
            if (data.position == 0) {
                data.position = resetValue
                val nextVal = getNextValue(data.index++)
                if (nextVal == null) {
                    println("Next value is null at index ${data.index - 1}")
                    return null
                }
                data.`val` = nextVal
            }
            bits = bits or (if (resb > 0) 1 else 0) * power
            power = power shl 1
        }
        
        println("Initial bits: $bits")
        
        val c = when (bits) {
            0 -> {
                println("Case 0: 8-bit character")
                bits = 0
                maxPower = 8
                power = 1
                while (power != maxPower) {
                    val resb = data.`val` and data.position
                    data.position = data.position shr 1
                    if (data.position == 0) {
                        data.position = resetValue
                        val nextVal = getNextValue(data.index++)
                        if (nextVal == null) return null
                        data.`val` = nextVal
                    }
                    bits = bits or (if (resb > 0) 1 else 0) * power
                    power = power shl 1
                }
                val char = bits.toChar().toString()
                println("8-bit character: '$char' (code: $bits)")
                char
            }
            1 -> {
                println("Case 1: 16-bit character")
                bits = 0
                maxPower = 16
                power = 1
                while (power != maxPower) {
                    val resb = data.`val` and data.position
                    data.position = data.position shr 1
                    if (data.position == 0) {
                        data.position = resetValue
                        val nextVal = getNextValue(data.index++)
                        if (nextVal == null) return null
                        data.`val` = nextVal
                    }
                    bits = bits or (if (resb > 0) 1 else 0) * power
                    power = power shl 1
                }
                val char = bits.toChar().toString()
                println("16-bit character: '$char' (code: $bits)")
                char
            }
            2 -> {
                println("Case 2: End of stream")
                return ""
            }
            else -> {
                println("Invalid initial bits: $bits")
                return null
            }
        }
        
        dictionary.add(c)
        var w = c
        result.append(c)
        
        println("Starting main loop with initial character: '$c'")
        
        var loopCount = 0
        while (true) {
            loopCount++
            if (loopCount > 1000) {
                println("Breaking infinite loop at iteration $loopCount")
                break
            }
            
            if (data.index > length) {
                println("Reached end of input at index ${data.index}")
                return result.toString()
            }
            
            bits = 0
            maxPower = numBits
            power = 1
            while (power != maxPower) {
                val resb = data.`val` and data.position
                data.position = data.position shr 1
                if (data.position == 0) {
                    data.position = resetValue
                    val nextVal = getNextValue(data.index++)
                    if (nextVal == null) {
                        println("Next value is null at index ${data.index - 1}")
                        return null
                    }
                    data.`val` = nextVal
                }
                bits = bits or (if (resb > 0) 1 else 0) * power
                power = power shl 1
            }
            
            when (bits) {
                0 -> {
                    bits = 0
                    maxPower = 8
                    power = 1
                    while (power != maxPower) {
                        val resb = data.`val` and data.position
                        data.position = data.position shr 1
                        if (data.position == 0) {
                            data.position = resetValue
                            val nextVal = getNextValue(data.index++)
                            if (nextVal == null) return null
                            data.`val` = nextVal
                        }
                        bits = bits or (if (resb > 0) 1 else 0) * power
                        power = power shl 1
                    }
                    dictionary.add(bits.toChar().toString())
                    dictSize++
                    enlargeIn--
                }
                1 -> {
                    bits = 0
                    maxPower = 16
                    power = 1
                    while (power != maxPower) {
                        val resb = data.`val` and data.position
                        data.position = data.position shr 1
                        if (data.position == 0) {
                            data.position = resetValue
                            val nextVal = getNextValue(data.index++)
                            if (nextVal == null) return null
                            data.`val` = nextVal
                        }
                        bits = bits or (if (resb > 0) 1 else 0) * power
                        power = power shl 1
                    }
                    dictionary.add(bits.toChar().toString())
                    dictSize++
                    enlargeIn--
                }
                2 -> {
                    println("End of stream marker found")
                    return result.toString()
                }
                else -> {
                    // Regular dictionary lookup - this is the main case
                }
            }
            
            if (enlargeIn == 0) {
                enlargeIn = 1 shl numBits
                numBits++
            }
            
            entry = if (dictionary.getOrNull(bits) != null) {
                dictionary[bits]
            } else if (bits == dictSize) {
                w + w[0]
            } else {
                println("Invalid dictionary index: $bits (dictionary size: ${dictionary.size}, dictSize: $dictSize)")
                return null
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
            
            if (loopCount % 50 == 0) {
                println("Loop $loopCount: result so far = '${result.toString().take(100)}...'")
            }
        }
        
        return result.toString()
    }
    
    private class Data {
        var `val`: Int = 0
        var position: Int = 0
        var index: Int = 0
    }
}

fun main() {
    println("=== LZ-String Decompression Debug ===")
    
    // Test with the actual Bianca URL configuration
    val testInput = "N4IgdghgtgpiBcIBCBLCYDGEQBoQGcMALAexIBsEQBBAWQBFcRYJz8EBtEcgV0yJABdPPgAOMDGjYJQARk7CQAJgV4AzKpAAWTQFZNANk3VOIAAoBRIXiSnqAJwAuQgL4ugA"
    
    println("Testing with input: $testInput")
    println("Length: ${testInput.length}")
    println()
    
    val result = LZStringDebug.decompressFromEncodedURIComponent(testInput)
    
    println()
    println("=== FINAL RESULT ===")
    println("Result: $result")
    
    if (result != null) {
        println("Result length: ${result.length}")
        if (result.startsWith("{")) {
            println("✓ Result looks like JSON")
        } else {
            println("✗ Result doesn't look like JSON")
        }
    }
}