package com.example.harrasment.keyboard;

import android.inputmethodservice.InputMethodService;
import android.inputmethodservice.Keyboard;
import android.inputmethodservice.KeyboardView;
import android.view.View;
import android.view.inputmethod.InputConnection;
import android.content.res.AssetFileDescriptor;
import android.widget.Toast;
import android.util.Log;

import org.tensorflow.lite.Interpreter;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.List;

import com.chaquo.python.Python;
import com.chaquo.python.PyObject;
import com.chaquo.python.android.AndroidPlatform;

public class SafeKeyboardService extends InputMethodService implements KeyboardView.OnKeyboardActionListener {

    private static final String TAG = "CyberShield_Log";

    private KeyboardView keyboardView;
    private Keyboard keyboard;
    private StringBuilder currentSessionBuffer = new StringBuilder();
    private boolean isCaps = false;
    private Interpreter tflite;
    private PyObject pythonAnalyzer;

    private static final String[] HARASSMENT_KEYWORDS = {"hate", "stupid", "ugly", "idiot", "moron"};

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            tflite = new Interpreter(loadModelFile());
        } catch (Exception e) {
            Log.e("SafeKeyboard", "Model loading failed: " + e.getMessage());
        }

        // Initialize Chaquopy
        if (!Python.isStarted()) {
            Python.start(new AndroidPlatform(this));
        }
        try {
            Python py = Python.getInstance();
            PyObject engineModule = py.getModule("keyboard_engine");
            pythonAnalyzer = engineModule; // Store the module object
            
            // Pass initial keywords and model path
            String keywords = getStoredKeywords();
            String modelPath = getFilesDir().getAbsolutePath() + "/model.tflite";
            pythonAnalyzer.callAttr("initialize", keywords.split(","), modelPath);
        } catch (Exception e) {
            Log.e("SafeKeyboard", "Python initialization failed: " + e.getMessage());
        }
    }

    private String getStoredKeywords() {
        return getSharedPreferences("SafeKeyboardPrefs", MODE_PRIVATE)
                .getString("keywords", "hate, stupid, ugly, idiot, moron");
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
            for (int i = 0; i < group.getChildCount(); i++) {
                setupKeyboardListeners(group.getChildAt(i));
            }
        } else if (view instanceof Button) {
            Button btn = (Button) view;
            btn.setOnClickListener(v -> handleKeyPress(btn));
        }
    }

    private void handleKeyPress(Button btn) {
        String text = btn.getText().toString();
        int keyCode = 0;
        String pythonInput = text;

        if ("DEL".equals(text)) {
            keyCode = 67; // Android delete keycode
            pythonInput = "";
        } else if ("SPACE".equals(text)) {
            pythonInput = " ";
        }

        if (pythonAnalyzer != null) {
            try {
                // Add debug log right before passing the character to Python
                Log.d(TAG, "Sending character to Python bridge: " + pythonInput);

                // Call Python's on_key_press
                PyObject result = pythonAnalyzer.callAttr("on_key_press", keyCode, pythonInput);
                String action = result.toString();

                InputConnection ic = getCurrentInputConnection();
                if (ic == null) return;

                if ("DELETE".equals(action)) {
                    ic.deleteSurroundingText(1, 0);
                } else if ("FLAG_CONTENT".equals(action)) {
                    // Update the Python output handling: warning log
                    Log.w(TAG, "ALERT: Malicious content intercepted from keyboard buffer.");
                    Toast.makeText(this, "Content Flagged", Toast.LENGTH_SHORT).show();
                } else if ("SAFE".equals(action)) {
                    // Update the Python output handling: info log
                    Log.i(TAG, "Content analyzed and marked safe.");
                    // Otherwise, commit the text normally
                    ic.commitText(pythonInput, 1);
                } else {
                    // Fallback for cases where action might be the raw text (if not updated)
                    ic.commitText(action, 1);
                }
            } catch (Exception e) {
                Log.e(TAG, "Bridge Error: " + e.getMessage());
            }
        }
    }

    @Override
    public void onKey(int primaryCode, int[] keyCodes) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;

        String buttonText = String.valueOf((char) primaryCode);
        int keyCode = primaryCode;

        if (pythonAnalyzer != null) {
            try {
                // Add a debug log right before passing the character to Python
                Log.d(TAG, "Sending character to Python bridge: " + buttonText);

                // Call Python's on_key_press
                PyObject result = pythonAnalyzer.callAttr("on_key_press", keyCode, buttonText);
                String action = result.toString();

                if ("DELETE".equals(action)) {
                    ic.deleteSurroundingText(1, 0);
                } else if ("FLAG_CONTENT".equals(action)) {
                    // When the Python bridge returns "FLAG_CONTENT", add a warning log
                    Log.w(TAG, "ALERT: Malicious content intercepted from keyboard buffer.");
                    Toast.makeText(this, "Content Flagged", Toast.LENGTH_SHORT).show();
                } else if ("SAFE".equals(action)) {
                    // When the Python bridge returns "SAFE", add an info log
                    Log.i(TAG, "Content analyzed and marked safe.");
                    ic.commitText(buttonText, 1);
                } else {
                    ic.commitText(buttonText, 1);
                }
            } catch (Exception e) {
                Log.e(TAG, "Bridge Error: " + e.getMessage());
                ic.commitText(buttonText, 1);
            }
        } else {
            ic.commitText(buttonText, 1);
        }
    }

    private void analyzeBuffer(String text) {
        if (text.isEmpty()) return;

        // Keyword-based fallback (Dynamic from Prefs)
        String content = text.toLowerCase();
        String[] keywords = getStoredKeywords().split(",");
        for (String word : keywords) {
            String trimmed = word.trim();
            if (!trimmed.isEmpty() && content.contains(trimmed.toLowerCase())) {
                Toast.makeText(this, R.string.harassment_warning, Toast.LENGTH_SHORT).show();
                Log.w("SafeKeyboard", "Detected harassment (Keyword): " + trimmed);
                return;
            }
        }

        // TFLite Inference
        if (tflite != null) {
            try {
                // Placeholder for actual preprocessing (e.g., Tokenization)
                float[][] input = new float[1][1]; // Example input shape
                float[][] output = new float[1][1]; // Example output shape
                
                tflite.run(input, output);
                
                // Assume output > 0.8 means harassment detected
                if (output[0][0] > 0.8f) {
                    Toast.makeText(this, R.string.harassment_warning, Toast.LENGTH_SHORT).show();
                    Log.w("SafeKeyboard", "Detected harassment (TFLite): score=" + output[0][0]);
                }
            } catch (Exception e) {
                Log.e("SafeKeyboard", "Inference failed: " + e.getMessage());
            }
        }

        // Chaquopy Python Inference
        if (pythonAnalyzer != null) {
            try {
                PyObject result = pythonAnalyzer.callAttr("analyze_text", text);
                List<PyObject> list = result.asList();
                if (!list.isEmpty()) {
                    Toast.makeText(this, "Python Detection: " + list.get(0).toString(), Toast.LENGTH_SHORT).show();
                    Log.w("SafeKeyboard", "Detected harassment (Python): " + list.toString());
                }
            } catch (Exception e) {
                Log.e("SafeKeyboard", "Python analysis failed: " + e.getMessage());
            }
        }
    }

    private MappedByteBuffer loadModelFile() throws IOException {
        AssetFileDescriptor fileDescriptor = this.getAssets().openFd("model.tflite");
        FileInputStream inputStream = new FileInputStream(fileDescriptor.getFileDescriptor());
        FileChannel fileChannel = inputStream.getChannel();
        long startOffset = fileDescriptor.getStartOffset();
        long declaredLength = fileDescriptor.getDeclaredLength();
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength);
    }

    @Override
    public void onPress(int primaryCode) {}


    @Override
    public void onRelease(int primaryCode) {}

    @Override
    public void onText(CharSequence text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        ic.commitText(text, 1);
        currentSessionBuffer.append(text);
    }

    @Override
    public void swipeLeft() {}

    @Override
    public void swipeRight() {}

    @Override
    public void swipeDown() {}

    @Override
    public void swipeUp() {}
}
