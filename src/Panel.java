package lan.home.tvlevel;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;

public final class Panel extends Activity {
    private TextView status;

    private TextView label(LinearLayout layout, String text, int size, int color) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER);
        layout.addView(view);
        return view;
    }

    private final Runnable refresh = new Runnable() {
        public void run() {
            status.setText(Level.status());
            status.postDelayed(this, 750);
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER);
        page.setBackgroundColor(0xff102433);
        label(page, "Ровный звук", 32, 0xffffffff);
        status = label(page, Level.status(), 20, 0xff69ebd1);
        label(page, "\nБаланс смягчает громкие сцены.\nНочь сильнее приглушает эффекты и выделяет тихие звуки.\n", 17, 0xffd0dce5);
        LinearLayout buttons = new LinearLayout(this);
        page.addView(buttons);
        setContentView(page);
        for (int id : new int[]{1, 2, 0}) {
            Button button = new Button(this);
            button.setText(id == 0 ? "Выключить" : Level.NAMES[id]);
            button.setTextSize(17);
            button.setAllCaps(false);
            button.setMinWidth((int)(158 * getResources().getDisplayMetrics().density));
            button.setOnFocusChangeListener((v, focus) -> {
                button.setBackgroundColor(focus ? 0xff69ebd1 : 0xff274657);
                button.setTextColor(focus ? 0xff102433 : 0xffffffff);
            });
            button.setBackgroundColor(0xff274657);
            button.setTextColor(0xffffffff);
            button.setOnClickListener(v -> {
                Intent cmd = new Intent(this, Level.class).putExtra("mode", id);
                if (id == 0) startService(cmd); else startForegroundService(cmd);
            });
            buttons.addView(button);
            if (id == Level.saved(this)) button.requestFocus();
        }
        label(page, "\nВыбранный режим сохраняется после перезагрузки.\nКнопка «Назад» вернёт к просмотру.", 14, 0xffa4bfcd);
    }

    @Override protected void onResume() { super.onResume(); refresh.run(); }
    @Override protected void onPause() { status.removeCallbacks(refresh); super.onPause(); }
}
