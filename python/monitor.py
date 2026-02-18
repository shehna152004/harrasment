import logging
from pynput import keyboard
from analyzer import HarassmentAnalyzer
from plyer import notification

# Setup logging
logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')

class KeystrokeMonitor:
    def __init__(self, keywords=None):
        self.analyzer = HarassmentAnalyzer(keywords)
        self.buffer = []
        self.listener = None

    def on_press(self, key):
        try:
            if hasattr(key, 'char') and key.char is not None:
                # Append character to buffer
                self.buffer.append(key.char)
                # Check buffer for phrases on every key press (optional, but catches mid-typing)
                self.check_buffer()
            elif key == keyboard.Key.space or key == keyboard.Key.enter:
                # Analysis on word boundary
                self.check_buffer()
                self.buffer.append(" ") # Keep space in buffer for phrase detection
            elif key == keyboard.Key.backspace:
                if self.buffer:
                    self.buffer.pop()
        except Exception as e:
            logging.error(f"Error processing key: {e}")

    def check_buffer(self):
        content = "".join(self.buffer)
        matches = self.analyzer.analyze(content)
        if matches:
            logging.warning(f"Detected harassment: {matches}")
            self.send_alert(matches)
            # Clear buffer after detection to avoid duplicate alerts? 
            # Or just keep it. Let's clear for now to be less noisy.
            self.buffer = []

    def send_alert(self, matches):
        try:
            notification.notify(
                title="Harassment Warning",
                message=f"Detected words: {', '.join(matches)}",
                app_name="Safe Keyboard Monitor",
                timeout=5
            )
        except Exception as e:
            logging.error(f"Failed to send notification: {e}")

    def start(self):
        logging.info("Starting Harassment Monitor... Press ESC to stop.")
        with keyboard.Listener(on_press=self.on_press) as listener:
            self.listener = listener
            listener.join()


if __name__ == "__main__":
    monitor = KeystrokeMonitor()
    monitor.start()
