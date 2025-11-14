#!/bin/bash

# Test the widget with a sample URL
echo "Copy the updated APK to your device and install it:"
echo "Location: /Users/evanmangiamele/AndroidStudioProjects/OssiningSchoolTodayWidget/app/build/outputs/apk/debug/app-debug.apk"
echo ""
echo "Test URLs you can try:"
echo "1. For testing with JSONPlaceholder (will fail but shows network works):"
echo "   https://jsonplaceholder.typicode.com/posts/1"
echo ""
echo "2. For testing with a simple JSON endpoint:"
echo "   https://httpbin.org/json"
echo ""
echo "3. Create your actual school data URL format like:"
echo "   https://your-domain.com/api/school?child=John&school=Elementary&menu=lunch&schedule=regular"