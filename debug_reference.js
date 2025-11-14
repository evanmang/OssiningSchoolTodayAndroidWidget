const LZString = require('lz-string');

console.log("=== Node.js LZ-String Reference ===");

const testInput = "N4IgdghgtgpiBcIBCBLCYDGEQBoQGcMALAexIBsEQBBAWQBFcRYJz8EBtEcgV0yJABdPPgAOMDGjYJQARk7CQAJgV4AzKpAAWTQFZNANk3VOIAAoBRIXiSnqAJwAuQgL4ugA";

console.log("Input:", testInput);
console.log("Input length:", testInput.length);

// Test the decompression
try {
  const result = LZString.decompressFromEncodedURIComponent(testInput);
  console.log("\nResult:", result);
  
  if (result) {
    console.log("Result length:", result.length);
    
    try {
      const parsed = JSON.parse(result);
      console.log("\nParsed JSON:");
      console.log(JSON.stringify(parsed, null, 2));
    } catch (e) {
      console.log("Failed to parse as JSON:", e.message);
    }
  }
} catch (error) {
  console.error("Error:", error.message);
}

// Test with character mapping
console.log("\n=== Character Mapping Analysis ===");
const keyStr = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+-$";
console.log("Key string:", keyStr);
console.log("Key length:", keyStr.length);

console.log("\nFirst 10 characters of input:");
for (let i = 0; i < Math.min(10, testInput.length); i++) {
  const char = testInput[i];
  const index = keyStr.indexOf(char);
  console.log(`  char[${i}] = '${char}' -> index ${index}`);
}