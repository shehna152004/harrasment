import tkinter as tk
from tkinter import scrolledtext
import threading
import logging
from monitor import KeystrokeMonitor

class MonitorGUI:
    def __init__(self, root):
        self.root = root
        self.root.title("Safe Keyboard Monitor")
        self.root.geometry("650x550")
        self.root.configure(bg="#F0F2F5")

        self.monitor = None
        self.monitor_thread = None

        self.setup_ui()
        self.setup_logging()

    def setup_ui(self):
        main_frame = tk.Frame(self.root, bg="#F0F2F5", padx=20, pady=20)
        main_frame.pack(fill=tk.BOTH, expand=True)

        header = tk.Label(main_frame, text="Harassment Monitor Dashboard", font=("Helvetica", 18, "bold"), bg="#F0F2F5", fg="#1C1E21")
        header.pack(pady=(0, 20))

        # Config Frame
        config_frame = tk.LabelFrame(main_frame, text=" Configuration ", font=("Helvetica", 10, "bold"), bg="#F0F2F5", padx=10, pady=10)
        config_frame.pack(fill=tk.X, pady=10)

        tk.Label(config_frame, text="Harassment Keywords:", bg="#F0F2F5", font=("Helvetica", 9)).pack(anchor=tk.W)
        self.keyword_entry = tk.Entry(config_frame, font=("Helvetica", 10), bd=1, relief=tk.FLAT)
        self.keyword_entry.insert(0, "hate, stupid, ugly, idiot, moron")
        self.keyword_entry.pack(fill=tk.X, pady=5)

        # Controls
        btn_frame = tk.Frame(main_frame, bg="#F0F2F5")
        btn_frame.pack(pady=10)

        self.start_button = tk.Button(btn_frame, text="Start Monitoring", command=self.start_monitoring, 
                                     bg="#1877F2", fg="white", font=("Helvetica", 10, "bold"), 
                                     padx=20, pady=8, bd=0, cursor="hand2")
        self.start_button.pack(side=tk.LEFT, padx=10)

        self.stop_button = tk.Button(btn_frame, text="Stop Monitoring", command=self.stop_monitoring, 
                                    bg="#E4E6EB", fg="#4B4F56", font=("Helvetica", 10, "bold"), 
                                    padx=20, pady=8, bd=0, state=tk.DISABLED, cursor="hand2")
        self.stop_button.pack(side=tk.LEFT, padx=10)

        # Log Area
        log_label = tk.Label(main_frame, text="Activity Logs", font=("Helvetica", 10, "bold"), bg="#F0F2F5", fg="#1C1E21")
        log_label.pack(anchor=tk.W, pady=(10, 5))
        
        self.log_area = scrolledtext.ScrolledText(main_frame, state='disabled', height=12, 
                                                 font=("Consolas", 9), bg="#1C1E21", fg="#00FF00", 
                                                 insertbackground="white")
        self.log_area.pack(fill=tk.BOTH, expand=True)

        footer = tk.Label(main_frame, text="Powered by TFLite (Experimental)", font=("Helvetica", 8, "italic"), bg="#F0F2F5", fg="#90949C")
        footer.pack(pady=(10, 0))

    def setup_logging(self):
        self.log_handler = TextHandler(self.log_area)
        self.log_handler.setFormatter(logging.Formatter('%(asctime)s - %(message)s', '%H:%M:%S'))
        logging.getLogger().addHandler(self.log_handler)

    def start_monitoring(self):
        keywords = [k.strip() for k in self.keyword_entry.get().split(",") if k.strip()]
        self.monitor = KeystrokeMonitor(keywords)
        
        self.start_button.config(state=tk.DISABLED, bg="#E4E6EB", fg="#90949C")
        self.stop_button.config(state=tk.NORMAL, bg="#FA3E3E", fg="white")
        self.keyword_entry.config(state=tk.DISABLED)
        
        self.monitor_thread = threading.Thread(target=self.monitor.start, daemon=True)
        self.monitor_thread.start()
        logging.info("--- Monitoring Session Started ---")

    def stop_monitoring(self):
        if self.monitor and self.monitor.listener:
            self.monitor.listener.stop()
            logging.info("--- Monitoring Session Stopped ---")
        
        self.start_button.config(state=tk.NORMAL, bg="#1877F2", fg="white")
        self.stop_button.config(state=tk.DISABLED, bg="#E4E6EB", fg="#4B4F56")
        self.keyword_entry.config(state=tk.NORMAL)

class TextHandler(logging.Handler):
    def __init__(self, text_widget):
        super().__init__()
        self.text_widget = text_widget

    def emit(self, record):
        msg = self.format(record)
        def append():
            self.text_widget.configure(state='normal')
            self.text_widget.insert(tk.END, msg + '\n')
            self.text_widget.configure(state='disabled')
            self.text_widget.yview(tk.END)
        self.text_widget.after(0, append)

if __name__ == "__main__":
    root = tk.Tk()
    gui = MonitorGUI(root)
    root.mainloop()
