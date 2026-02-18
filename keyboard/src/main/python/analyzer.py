import re
import os

class HarassmentAnalyzer:
    def __init__(self, keywords=None, model_path=None):
        self.keywords = keywords or ["hate", "stupid", "ugly", "idiot", "moron"]
        
        self.interpreter = None
        if model_path and os.path.exists(model_path):
            try:
                # Use tflite_runtime as requested in Gradle
                from tflite_runtime.interpreter import Interpreter
                self.interpreter = Interpreter(model_path=model_path)
                self.interpreter.allocate_tensors()
            except ImportError:
                print("tflite-runtime not found. TFLite inference disabled.")
            except Exception as e:
                print(f"Failed to load TFLite model: {e}")

    def analyze(self, text):
        """Analyzes text for harassment using keywords and TFLite."""
        if not text:
            return []
            
        text = text.lower()
        found = []
        
        # Keyword-based check (High priority/Fallback)
        for word in self.keywords:
            pattern = rf'\b{re.escape(word.lower())}\b'
            if re.search(pattern, text):
                found.append(word)
        
        # TFLite Inference
        if self.interpreter:
            try:
                input_details = self.interpreter.get_input_details()
                output_details = self.interpreter.get_output_details()
                
                # Basic tokenization (Dummy implementation)
                # In a real scenario, this would use a vocabulary mapping
                input_data = self._preprocess(text, input_details[0]['shape'])
                
                self.interpreter.set_tensor(input_details[0]['index'], input_data)
                self.interpreter.invoke()
                output_data = self.interpreter.get_tensor(output_details[0]['index'])
                
                if output_data[0][0] > 0.8: # Threshold
                    found.append("AI Detection")
            except Exception as e:
                print(f"Inference failed: {e}")
                
        return sorted(list(set(found)))

    def _preprocess(self, text, shape):
        """Placeholder for actual tokenization/vectorization."""
        import numpy as np
        # This is a dummy vector. Real models require specific vectorization.
        return np.array([[len(text) % 100]], dtype=np.float32).reshape(shape)
