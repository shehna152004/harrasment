import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.InputMethodInfo;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private TextView tvStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvStatus = findViewById(R.id.tv_status);
        Button btnEnable = findViewById(R.id.btn_enable);
        Button btnSelect = findViewById(R.id.btn_select);

        btnEnable.setOnClickListener(v -> {
            Intent intent = new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS);
            startActivity(intent);
        });

        btnSelect.setOnClickListener(v -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showInputMethodPicker();
            }
        });

        Button btnChat = findViewById(R.id.btn_chat);
        btnChat.setOnClickListener(v -> {
            Intent intent = new Intent(this, ChatActivity.class);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkKeyboardStatus();
    }

    private void checkKeyboardStatus() {
        boolean isEnabled = false;
        boolean isSelected = false;
        String packageId = getPackageName();

        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) {
            List<InputMethodInfo> enabledInputMethodList = imm.getEnabledInputMethodList();
            for (InputMethodInfo info : enabledInputMethodList) {
                if (info.getPackageName().equals(packageId)) {
                    isEnabled = true;
                    break;
                }
            }
            
            String currentImeId = Settings.Secure.getString(getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
            if (currentImeId != null && currentImeId.contains(packageId)) {
                isSelected = true;
            }
        }

        if (isSelected) {
            tvStatus.setText("Safe Keyboard is active");
            tvStatus.setTextColor(android.graphics.Color.parseColor("#4CAF50"));
        } else if (isEnabled) {
            tvStatus.setText("Safe Keyboard is enabled but not selected");
            tvStatus.setTextColor(android.graphics.Color.parseColor("#FF9800"));
        } else {
            tvStatus.setText("Safe Keyboard is disabled");
            tvStatus.setTextColor(android.graphics.Color.parseColor("#F44336"));
        }
    }
}
