## Debug Instructions

1. **Install the new APK** with enhanced logging
2. **Check Android logs** using one of these methods:
   - Android Studio: View → Tool Windows → Logcat
   - ADB command: `adb logcat -s ConfigDebug WidgetDebug`
3. **Add the widget** and watch for these log messages:
   - "Configuration activity started"
   - "Widget ID from intent: [number]" 
   - "Configuration activity setup complete"
4. **Enter a URL** and tap "Add widget", watch for:
   - "Starting configuration for widget ID: [number]"
   - "DataStore save completed"
   - "Verification: saved URL = [url]"
   - "Widget update completed"

## Test URLs

**Local test (if on same WiFi):**
```
http://192.168.1.60:8000/test_data.json
```

**Public test API:**
```
https://httpbin.org/json
```

## Debugging Questions

1. **Does the configuration screen appear at all when you add the widget?**
2. **Do you see any toast messages when you tap "Add widget"?**
3. **Are there any error messages in Android logs?**

The key insight from your screenshot:
- Widget ID = 15 ✅ 
- Keys in store = 0 ❌ (Nothing saved!)

This suggests either:
- Configuration activity not running
- DataStore save failing
- Widget ID mismatch
- Timing issue with widget updates