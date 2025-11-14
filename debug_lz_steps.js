// Debug LZ-String step by step to understand the algorithm
const LZString = require('lz-string');

const compressed = "N4IgdghgtgpiBcIBCBLCYDGEQBoQGcMALAexIBsEQBBAWQBFcRYJz8EBtEcgV0yJABdPPgAOMDGjYJQARk7CQAJgV4AzKpAAWTQFZNANk3VOIAAoBRIXiSnqAJwAuQgL4ugA";

console.log("Input:", compressed);

// Step 1: URL decode
const urlDecoded = decodeURIComponent(compressed);
console.log("URL decoded:", urlDecoded);
console.log("Same as input:", urlDecoded === compressed);

// Step 2: Decompress
const result = LZString.decompressFromEncodedURIComponent(compressed);
console.log("Final result:", result);

// Let's also test the intermediate base64 step
console.log("\nTesting manual steps:");

// The LZ-String library should handle this internally, but let's see what happens
// if we try to decode it step by step
const keyStr = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+-$";

console.log("Key string:", keyStr);
console.log("First few chars of compressed:", compressed.substring(0, 10));
console.log("Character indices:");
for (let i = 0; i < Math.min(10, compressed.length); i++) {
    const char = compressed[i];
    const index = keyStr.indexOf(char);
    console.log(`  ${char} -> ${index}`);
}