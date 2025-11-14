const LZString = require('lz-string');

// Test with the actual URL data
const testData = "N4IgdghgtgpiBcIBCBLCYDGEQBoQGcMALAexIBsEQBBAWQBFcRYJz8EBtEcgV0yJABdPPgAOMDGjYJQARk7CQAJgV4AzKpAAWTQFZNANk3VOIAAoBRIXiSnqAJwAuQgL4ugA";

console.log("🧪 Testing LZ-String decompression");
console.log("Input:", testData);

try {
    // Step 1: URI decode
    const uriDecoded = decodeURIComponent(testData);
    console.log("URI decoded:", uriDecoded);
    
    // Step 2: LZ decompress
    const result = LZString.decompressFromEncodedURIComponent(testData);
    console.log("✅ Decompressed:", result);
    
    if (result) {
        const parsed = JSON.parse(result);
        console.log("👤 Profile data:");
        console.log("  Name:", parsed.name);
        console.log("  School:", parsed.school);
        console.log("  Meals:", parsed.meals);
        console.log("  Specials:", Object.keys(parsed.specials));
        
        // Test API URL generation
        const date = new Date().toISOString().split('T')[0];
        const apiUrl = `https://ossining-school-today.vercel.app/api/school-day?school=${parsed.school}&date=${date}`;
        console.log("🌐 API URL:", apiUrl);
    }
} catch (error) {
    console.error("❌ Error:", error.message);
}
