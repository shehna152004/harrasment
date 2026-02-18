<#
.SYNOPSIS
    Final Master Setup Script for CyberShield: Safe Keyboard & Chat
    Recreates the entire project ecosystem (Android, Python, Gradle).
.USAGE
    Run in the project root directory to reconstruct all files.
#>

$root = Get-Location

function Create-File($path, $content) {
    $fullPath = Join-Path $root $path
    $dir = Split-Path $fullPath
    if (!(Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    [System.IO.File]::WriteAllText($fullPath, $content)
    Write-Host "Reconstructed: $path" -ForegroundColor Green
}

Write-Host "--- CyberShield Project Reconstruction Starting ---" -ForegroundColor Cyan

# === 1. GRADLE CONFIGURATION ===

Create-File "build.gradle" @'
buildscript {
    repositories { google(); mavenCentral(); maven { url "https://chaquo.com/maven" } }
    dependencies {
        classpath 'com.android.tools.build:gradle:8.2.0'
        classpath 'com.chaquo.python:gradle:15.0.0'
    }
}
allprojects {
    repositories { google(); mavenCentral(); maven { url "https://chaquo.com/maven" } }
}
'@

Create-File "settings.gradle" "rootProject.name = 'CyberShield'`ninclude ':app'`ninclude ':keyboard'"

Create-File "app/build.gradle" @'
plugins { id 'com.android.application' }
android {
    namespace 'com.example.harrasment'
    compileSdk 34
    defaultConfig { minSdk 24; targetSdk 34; applicationId "com.example.harrasment" }
}
dependencies {
    implementation project(':keyboard')
    implementation 'androidx.appcompat:appcompat:1.6.1'
    implementation 'com.google.android.material:material:1.11.0'
    implementation 'androidx.recyclerview:recyclerview:1.3.0'
}
'@

Create-File "keyboard/build.gradle" @'
plugins { id 'com.android.library'; id 'com.chaquo.python' }
android {
    namespace 'com.example.harrasment.keyboard'
    compileSdk 34
    defaultConfig {
        minSdk 24; targetSdk 34
        ndk { abiFilters "armeabi-v7a", "arm64-v8a", "x86", "x86_64" }
        python { buildPython "python"; pip { install "tflite-runtime" } }
    }
}
dependencies {
    implementation 'androidx.appcompat:appcompat:1.6.1'
    implementation 'com.google.android.material:material:1.11.0'
}
'@

# === 2. ANDROID MANIFESTS ===

Create-File "app/src/main/AndroidManifest.xml" @'
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="com.example.harrasment">
    <application android:theme="@style/Theme.MaterialComponents.DayNight.NoActionBar" android:label="Safe Chat">
        <activity android:name=".MainActivity" android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
        <activity android:name=".ChatActivity" android:label="Safe Chat" />
    </application>
</manifest>
'@

Create-File "keyboard/src/main/AndroidManifest.xml" @'
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="com.example.harrasment.keyboard">
    <application>
        <service android:name=".SafeKeyboardService" android:permission="android.permission.BIND_INPUT_METHOD" android:exported="true">
            <intent-filter><action android:name="android.view.InputMethod" /></intent-filter>
            <meta-data android:name="android.view.im" android:resource="@xml/method" />
        </service>
    </application>
</manifest>
'@

Create-File "keyboard/src/main/res/xml/method.xml" @'
<input-method xmlns:android="http://schemas.android.com/apk/res/android">
    <subtype android:label="English (US)" android:imeSubtypeLocale="en_US" android:imeSubtypeMode="keyboard" />
</input-method>
'@

# === 3. CORE LOGIC (JAVA) ===

Create-File "keyboard/src/main/java/com/example/harrasment/keyboard/SafeKeyboardService.java" @'
package com.example.harrasment.keyboard;
import android.inputmethodservice.InputMethodService;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputConnection;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;
import com.chaquo.python.Python;
import com.chaquo.python.PyObject;
import com.chaquo.python.android.AndroidPlatform;

public class SafeKeyboardService extends InputMethodService {
    private static final String TAG = "CyberShield_Log";
    private PyObject pythonBrain;

    @Override
    public void onCreate() {
        super.onCreate();
        if (!Python.isStarted()) { Python.start(new AndroidPlatform(this)); }
        try {
            pythonBrain = Python.getInstance().getModule("keyboard_engine");
            pythonBrain.callAttr("initialize");
        } catch (Exception e) { Log.e(TAG, "Python initialization failed: " + e.getMessage()); }
    }

    @Override
    public View onCreateInputView() {
        View root = getLayoutInflater().inflate(R.layout.keyboard_view, null);
        setupKeyboardListeners(root);
        return root;
    }

    private void setupKeyboardListeners(View view) {
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) setupKeyboardListeners(group.getChildAt(i));
        } else if (view instanceof Button) {
            view.setOnClickListener(v -> handleKeyPress((Button)view));
        }
    }

    private void handleKeyPress(Button btn) {
        String btnText = btn.getText().toString();
        int keyCode = "DEL".equals(btnText) ? 67 : 0;
        String pythonInput = "DEL".equals(btnText) ? "" : ("SPACE".equals(btnText) ? " " : btnText);

        if (pythonBrain != null) {
            try {
                Log.d(TAG, "Sending character to Python bridge: " + pythonInput);
                String action = pythonBrain.callAttr("on_key_press", keyCode, pythonInput).toString();
                InputConnection ic = getCurrentInputConnection();
                if (ic == null) return;

                if ("DELETE".equals(action)) ic.deleteSurroundingText(1, 0);
                else if ("FLAG_CONTENT".equals(action)) {
                    Log.w(TAG, "ALERT: Malicious content intercepted from keyboard buffer.");
                    Toast.makeText(this, "Flagged Content Detected", Toast.LENGTH_SHORT).show();
                } else if ("SAFE".equals(action)) {
                    Log.i(TAG, "Content analyzed and marked safe.");
                    ic.commitText(pythonInput, 1);
                } else ic.commitText(action, 1);
            } catch (Exception e) { Log.e(TAG, "Bridge Error: " + e.getMessage()); }
        }
    }
}
'@

# === 4. PYTHON ENGINE ===

Create-File "keyboard/src/main/python/analyzer.py" @'
import re
class HarassmentAnalyzer:
    def __init__(self, keywords=None):
        self.keywords = keywords or ["hate", "stupid", "ugly", "idiot", "moron"]
    def analyze(self, text):
        if not text: return []
        text = text.lower()
        return [w for w in self.keywords if re.search(rf'\b{re.escape(w.lower())}\b', text)]
'@

Create-File "keyboard/src/main/python/keyboard_engine.py" @'
from analyzer import HarassmentAnalyzer
_analyzer = None
def initialize():
    global _analyzer
    _analyzer = HarassmentAnalyzer()
def on_key_press(code, text):
    if _analyzer is None: initialize()
    if code == 67: return "DELETE"
    return "FLAG_CONTENT" if _analyzer.analyze(text) else "SAFE"
'@

# === 5. DESKTOP MONITOR TOOLS ===

Create-File "python/monitor.py" @'
from pynput import keyboard
class HarassmentMonitor:
    def __init__(self, callback): self.callback = callback
    def start(self): keyboard.Listener(on_press=lambda k: self.callback(k.char if hasattr(k,'char') else '')).start()
'@

Create-File "python/gui.py" @'
import tkinter as tk
class MonitorGUI:
    def __init__(self):
        root = tk.Tk(); root.title("CyberShield Monitor")
        txt = tk.Text(root); txt.pack()
        tk.Button(root, text="Start Monitor", command=lambda: txt.insert(tk.END, "Monitoring...\n")).pack()
        root.mainloop()
if __name__ == "__main__": MonitorGUI()
'@

# === 6. XML LAYOUTS & STYLES ===

Create-File "keyboard/src/main/res/layout/keyboard_view.xml" @'
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent" android:layout_height="wrap_content"
    android:orientation="vertical" android:background="#1A1A1A" android:padding="4dp">
    <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="horizontal">
        <Button style="@style/KeyButton" android:text="Q"/><Button style="@style/KeyButton" android:text="W"/>
        <Button style="@style/KeyButton" android:text="E"/><Button style="@style/KeyButton" android:text="R"/>
        <Button style="@style/KeyButton" android:text="T"/><Button style="@style/KeyButton" android:text="Y"/>
        <Button style="@style/KeyButton" android:text="U"/><Button style="@style/KeyButton" android:text="I"/>
        <Button style="@style/KeyButton" android:text="O"/><Button style="@style/KeyButton" android:text="P"/>
    </LinearLayout>
    <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="horizontal">
        <Button style="@style/KeyButton" android:text="A"/><Button style="@style/KeyButton" android:text="S"/>
        <Button style="@style/KeyButton" android:text="D"/><Button style="@style/KeyButton" android:text="F"/>
        <Button style="@style/KeyButton" android:text="G"/><Button style="@style/KeyButton" android:text="H"/>
        <Button style="@style/KeyButton" android:text="J"/><Button style="@style/KeyButton" android:text="K"/>
        <Button style="@style/KeyButton" android:text="L"/><Button id="@+id/btn_delete" style="@style/KeyButton" android:text="DEL"/>
    </LinearLayout>
    <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="horizontal">
        <Button id="@+id/btn_space" style="@style/KeyButton" android:layout_width="match_parent" android:text="SPACE"/>
    </LinearLayout>
</LinearLayout>
'@

Create-File "keyboard/src/main/res/values/styles.xml" @'
<resources>
    <style name="KeyButton" parent="Widget.MaterialComponents.Button">
        <item name="android:layout_width">0dp</item><item name="android:layout_height">60dp</item>
        <item name="android:layout_weight">1</item><item name="android:layout_margin">1dp</item>
        <item name="android:backgroundTint">#2C2C2C</item><item name="android:textColor">#FFFFFF</item>
    </style>
</resources>
'@

Create-File "app/src/main/res/layout/activity_chat.xml" @'
<RelativeLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent" android:layout_height="match_parent" android:background="#F0F2F5">
    <androidx.recyclerview.widget.RecyclerView android:id="@+id/rv_chat"
        android:layout_width="match_parent" android:layout_height="match_parent" android:layout_above="@+id/ll_input"/>
    <LinearLayout android:id="@+id/ll_input" android:layout_width="match_parent" 
        android:layout_height="wrap_content" android:layout_alignParentBottom="true" android:padding="8dp">
        <EditText android:id="@+id/et_message" android:layout_width="0dp" android:layout_weight="1" android:layout_height="wrap_content" android:hint="Safe typing..."/>
        <Button android:id="@+id/btn_send" android:layout_width="wrap_content" android:layout_height="wrap_content" android:text="Send"/>
    </LinearLayout>
</RelativeLayout>
'@

Write-Host "--- CyberShield Project Reconstructed Successfully ---" -ForegroundColor Cyan
