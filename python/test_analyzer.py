from analyzer import HarassmentAnalyzer
import logging

def test_analyzer():
    # Initialize without TFLite model first (keyword focus)
    analyzer = HarassmentAnalyzer()
    
    test_cases = [
        ("Hello world", []),
        ("You are such a moron!", ["moron"]),
        ("I hate this thing", ["hate"]),
        ("That is stupid", ["stupid"]),
        ("Normal text here", [])
    ]
    
    print("--- Starting Harassment Analyzer Test (Keyword-based) ---")
    all_passed = True
    for text, expected in test_cases:
        result = analyzer.analyze(text)
        if set(result) == set(expected):
            print(f"[PASS] Input: '{text}' -> Detected: {result}")
        else:
            print(f"[FAIL] Input: '{text}' -> Expected: {expected}, Got: {result}")
            all_passed = False
            
    if all_passed:
        print("\nAll keyword tests PASSED!")
    else:
        print("\nSome tests FAILED.")

if __name__ == "__main__":
    test_analyzer()
