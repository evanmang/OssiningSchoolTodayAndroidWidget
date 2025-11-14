import java.net.URLDecoder

/**
 * Simple LZ-String debugging
 */

object LZStringDebug {
    
    private const val KEY_STR_URI_SAFE = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+-\$"
    
    fun test() {
        println("=== LZ-String Decompression Debug ===")
        
        val testInput = "N4IgdghgtgpiBcIBCBLCYDGEQBoQGcMALAexIBsEQBBAWQBFcRYJz8EBtEcgV0yJABdPPgAOMDGjYJQARk7CQAJgV4AzKpAAWTQFZNANk3VOIAAoBRIXiSnqAJwAuQgL4ugA"
        
        println("Input: $testInput")
        println("Length: ${testInput.length}")
        
        // Test URL decoding first
        val urlDecoded = URLDecoder.decode(testInput, "UTF-8")
        println("URL decoded: ${urlDecoded.take(50)}...")
        println("URL decode changed: ${urlDecoded != testInput}")
        
        // Test character mapping
        println("\nCharacter mapping:")
        testInput.take(10).forEachIndexed { i, char ->
            val index = KEY_STR_URI_SAFE.indexOf(char)
            println("  char[$i] = '$char' -> index $index")
        }
        
        // Simple test: try to get first few values
        println("\nTesting getNextValue function:")
        for (i in 0..5) {
            val char = urlDecoded.getOrNull(i)
            if (char != null) {
                val index = KEY_STR_URI_SAFE.indexOf(char)
                println("  getNextValue($i) = '$char' -> $index")
            }
        }
    }
}

fun main() {
    LZStringDebug.test()
}