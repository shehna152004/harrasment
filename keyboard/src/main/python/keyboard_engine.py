from analyzer import HarassmentAnalyzer

# Singleton instance for high performance
_analyzer = None

def initialize(keywords_list=None, model_path=None):
    """
    Called from Java when the keyboard is started or settings change.
    """
    global _analyzer
    _analyzer = HarassmentAnalyzer(keywords=keywords_list, model_path=model_path)
    return True

def on_key_press(key_code, text):
    """
    Handles key presses from Android.
    Returns: "DELETE", "FLAG_CONTENT", or the text to commit.
    """
    global _analyzer
    if _analyzer is None:
        initialize()
    
    # Handle Delete
    if key_code == 67:
        return "DELETE"
    
    # Analyze text for harassment
    results = _analyzer.analyze(text)
    if results:
        # If any harassment detected, we flag it
        return "FLAG_CONTENT"
        
    return "SAFE"
