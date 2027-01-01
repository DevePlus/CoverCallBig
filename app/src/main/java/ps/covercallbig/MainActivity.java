package ps.covercallbig;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Insets;
import android.os.Build;
import android.view.WindowInsets;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.provider.CallLog;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.provider.Settings;
import android.telecom.TelecomManager;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    // نسخة المتجر لا تقرأ سجل المكالمات: سياسة Google Play تحصره بتطبيق الهاتف الافتراضي
    private static final String[] PERMISSIONS = BuildConfig.CALL_LOG
            ? new String[]{Manifest.permission.READ_CONTACTS, Manifest.permission.READ_CALL_LOG,
                    Manifest.permission.CALL_PHONE}
            : new String[]{Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE};
    private static final int[] COLORS = {
            0xFF0F9D6E, 0xFF2F6FED, 0xFF8B52D9, 0xFFD9534F, 0xFFC77700, 0xFF0E8FA8, 0xFFC2457F
    };

    private static final class Person {
        String name;
        String photo;
        String lookup;
        boolean starred;
        Bitmap bitmap;
        int calls;
        long last;
        // أول رقم هو الافتراضي، ثم يغلب الرقم الأكثر استعمالاً
        final Map<String, String> numbers = new HashMap<>();
        final Map<String, Integer> numberCalls = new HashMap<>();
        String number;
        int numberBest = -1;
    }

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final List<Person> people = new ArrayList<>();
    private final Adapter adapter = new Adapter();
    private ListView list;
    private TextView message;
    private boolean asked;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        list = new ListView(this);
        list.setDivider(new ColorDrawable(Color.TRANSPARENT));
        list.setDividerHeight(0);
        list.setVerticalScrollBarEnabled(false);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> call(people.get(position)));
        root.addView(list);

        message = new TextView(this);
        message.setTextColor(Color.WHITE);
        message.setGravity(Gravity.CENTER);
        root.addView(message);
        if (Build.VERSION.SDK_INT >= 30) {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return insets;
            });
        }
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (granted()) {
            load();
            return;
        }
        showMessage((BuildConfig.CALL_LOG ? "اسمح بالوصول لجهات الاتصال وسجل المكالمات" : "اسمح بالوصول لجهات الاتصال والهاتف")
                + "\nاضغط هنا للسماح", v -> {
            // بعد الرفض المتكرر لا يظهر طلب الإذن، فنفتح إعدادات التطبيق
            boolean blocked = asked;
            for (String p : PERMISSIONS) {
                if (shouldShowRequestPermissionRationale(p)) blocked = false;
            }
            if (blocked) {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", getPackageName(), null)));
            } else {
                requestPermissions(PERMISSIONS, 1);
            }
        });
        if (!asked) {
            asked = true;
            requestPermissions(PERMISSIONS, 1);
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        if (granted()) load();
    }

    @Override
    protected void onDestroy() {
        worker.shutdown();
        super.onDestroy();
    }

    private boolean granted() {
        for (String p : PERMISSIONS) {
            if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) return false;
        }
        return true;
    }

    /** وحدة قياس نسبية: عرض الشاشة الخارجية للفليب 4 = 512 */
    private int u(float value) {
        int width = getResources().getDisplayMetrics().widthPixels;
        return Math.round(value * Math.min(width, 1100) / 512f);
    }

    private void text(TextView view, float size) {
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, u(size));
    }

    private void showMessage(String value, View.OnClickListener action) {
        text(message, 24);
        message.setPadding(u(20), 0, u(20), 0);
        message.setText(value);
        message.setOnClickListener(action);
        message.setVisibility(View.VISIBLE);
        list.setVisibility(View.GONE);
    }

    private void load() {
        if (people.isEmpty()) showMessage("جارِ التحميل…", null);
        worker.execute(() -> {
            try {
                List<Person> result = read();
                runOnUiThread(() -> show(result));
            } catch (RuntimeException e) {
                runOnUiThread(() -> showMessage("تعذّرت قراءة الأسماء\nاضغط للمحاولة مرة ثانية", v -> load()));
            }
        });
    }

    private void show(List<Person> result) {
        people.clear();
        people.addAll(result);
        adapter.notifyDataSetChanged();
        if (people.isEmpty()) {
            showMessage("لا توجد أسماء لها أرقام", null);
        } else {
            message.setVisibility(View.GONE);
            list.setVisibility(View.VISIBLE);
        }
    }

    /** توحيد صيغ الرقم: ‎+970 و‎+972 و00 و0 في البداية */
    static String key(String number) {
        if (number == null) return "";
        String d = number.replaceAll("[^0-9]", "");
        if (d.startsWith("00")) d = d.substring(2);
        if (d.startsWith("970") || d.startsWith("972")) d = d.substring(3);
        if (d.startsWith("0")) d = d.substring(1);
        return d.length() > 9 ? d.substring(d.length() - 9) : d;
    }

    private List<Person> read() {
        Map<Long, Person> byId = new HashMap<>();
        Map<String, Person> byNumber = new HashMap<>();
        String[] columns = {Phone.CONTACT_ID, Phone.DISPLAY_NAME_PRIMARY, Phone.NUMBER,
                Phone.PHOTO_THUMBNAIL_URI, Phone.IS_SUPER_PRIMARY,
                Phone.LOOKUP_KEY, Phone.STARRED};
        try (Cursor c = getContentResolver().query(Phone.CONTENT_URI, columns, null, null, null)) {
            while (c != null && c.moveToNext()) {
                String number = c.getString(2);
                String key = key(number);
                if (key.isEmpty()) continue;
                Person p = byId.get(c.getLong(0));
                if (p == null) {
                    p = new Person();
                    p.name = c.getString(1) == null ? number : c.getString(1);
                    p.photo = c.getString(3);
                    p.number = number;
                    p.lookup = c.getString(5);
                    p.starred = c.getInt(6) != 0;
                    byId.put(c.getLong(0), p);
                }
                if (c.getInt(4) != 0) p.number = number;
                p.numbers.put(key, number);
                byNumber.put(key, p);
            }
        }

        if (BuildConfig.CALL_LOG) {
            countFromCallLog(byNumber);
        } else {
            SharedPreferences counts = counts();
            for (Person p : byId.values()) {
                p.calls = counts.getInt("n:" + p.lookup, 0);
                p.last = counts.getLong("t:" + p.lookup, 0);
            }
        }

        List<Person> result = new ArrayList<>(byId.values());
        for (Person p : result) {
            for (Map.Entry<String, Integer> e : p.numberCalls.entrySet()) {
                if (e.getValue() > p.numberBest && p.numbers.containsKey(e.getKey())) {
                    p.numberBest = e.getValue();
                    p.number = p.numbers.get(e.getKey());
                }
            }
            if (p.photo != null) {
                try (InputStream in = getContentResolver().openInputStream(Uri.parse(p.photo))) {
                    p.bitmap = BitmapFactory.decodeStream(in);
                } catch (Exception ignored) {
                    // صورة تالفة أو محذوفة: يظهر الحرف الأول بدلها
                }
            }
        }
        Collator names = Collator.getInstance(new Locale("ar"));
        Collections.sort(result, (a, b) -> {
            if (a.calls != b.calls) return Integer.compare(b.calls, a.calls);
            if (a.last != b.last) return Long.compare(b.last, a.last);
            if (a.starred != b.starred) return a.starred ? -1 : 1;
            return names.compare(a.name, b.name);
        });
        return result;
    }

    private void countFromCallLog(Map<String, Person> byNumber) {
        String[] callColumns = {CallLog.Calls.NUMBER, CallLog.Calls.TYPE, CallLog.Calls.DATE};
        try (Cursor c = getContentResolver().query(CallLog.Calls.CONTENT_URI, callColumns, null, null, null)) {
            while (c != null && c.moveToNext()) {
                int type = c.getInt(1);
                // تُحسب المكالمات الصادرة والواردة المُجابة فقط
                if (type != CallLog.Calls.OUTGOING_TYPE && type != CallLog.Calls.INCOMING_TYPE) continue;
                String key = key(c.getString(0));
                Person p = byNumber.get(key);
                if (p == null) continue;
                p.calls++;
                p.last = Math.max(p.last, c.getLong(2));
                p.numberCalls.merge(key, 1, Integer::sum);
            }
        }
    }

    private SharedPreferences counts() {
        return getSharedPreferences("counts", MODE_PRIVATE);
    }

    private void call(Person p) {
        if (checkSelfPermission(Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) return;
        try {
            getSystemService(TelecomManager.class)
                    .placeCall(Uri.fromParts("tel", p.number, null), new Bundle());
            if (!BuildConfig.CALL_LOG) {
                counts().edit().putInt("n:" + p.lookup, p.calls + 1)
                        .putLong("t:" + p.lookup, System.currentTimeMillis()).apply();
            }
            Toast.makeText(this, "جارِ الاتصال بـ " + p.name, Toast.LENGTH_SHORT).show();
        } catch (RuntimeException e) {
            Toast.makeText(this, "تعذّر إجراء المكالمة", Toast.LENGTH_LONG).show();
        }
    }

    private static String count(int calls) {
        if (calls == 0) return "لا مكالمات";
        if (calls == 1) return "مكالمة واحدة";
        if (calls == 2) return "مكالمتان";
        int rest = calls % 100;
        return calls + (rest >= 3 && rest <= 10 ? " مكالمات" : " مكالمة");
    }

    private static final class Row {
        TextView letter, name, info;
        ImageView photo;
    }

    private final class Adapter extends BaseAdapter {
        @Override public int getCount() { return people.size(); }
        @Override public Object getItem(int position) { return people.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View view, ViewGroup parent) {
            Row row;
            if (view == null || view.getMinimumHeight() != u(86)) {
                row = new Row();
                view = build(row);
                view.setTag(row);
            } else {
                row = (Row) view.getTag();
            }
            Person p = people.get(position);
            row.name.setText(p.name);
            row.info.setText(count(p.calls));
            row.letter.setText(p.name.isEmpty() ? "؟" : new String(Character.toChars(p.name.codePointAt(0))));
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(COLORS[Math.floorMod(p.name.hashCode(), COLORS.length)]);
            row.letter.setBackground(circle);
            row.photo.setImageBitmap(p.bitmap);
            row.photo.setVisibility(p.bitmap == null ? View.GONE : View.VISIBLE);
            return view;
        }

        private View build(Row row) {
            LinearLayout box = new LinearLayout(MainActivity.this);
            box.setGravity(Gravity.CENTER_VERTICAL);
            box.setMinimumHeight(u(86));
            box.setPadding(u(14), u(7), u(14), u(7));

            FrameLayout avatar = new FrameLayout(MainActivity.this);
            row.letter = new TextView(MainActivity.this);
            row.letter.setTextColor(Color.WHITE);
            row.letter.setGravity(Gravity.CENTER);
            row.letter.setTypeface(Typeface.DEFAULT_BOLD);
            text(row.letter, 34);
            avatar.addView(row.letter, new FrameLayout.LayoutParams(-1, -1));
            row.photo = new ImageView(MainActivity.this);
            row.photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
            row.photo.setClipToOutline(true);
            row.photo.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View v, Outline outline) {
                    outline.setOval(0, 0, v.getWidth(), v.getHeight());
                }
            });
            avatar.addView(row.photo, new FrameLayout.LayoutParams(-1, -1));
            box.addView(avatar, new LinearLayout.LayoutParams(u(70), u(70)));

            LinearLayout words = new LinearLayout(MainActivity.this);
            words.setOrientation(LinearLayout.VERTICAL);
            row.name = line(34, Color.WHITE);
            row.name.setTypeface(Typeface.DEFAULT_BOLD);
            row.info = line(22, 0xFF9AA4AE);
            words.addView(row.name);
            words.addView(row.info);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1);
            params.setMarginStart(u(16));
            box.addView(words, params);

            box.setBackground(new RippleDrawable(ColorStateList.valueOf(0x66FFFFFF), null,
                    new ColorDrawable(Color.WHITE)));
            return box;
        }

        private TextView line(float size, int color) {
            TextView t = new TextView(MainActivity.this);
            text(t, size);
            t.setTextColor(color);
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
            t.setIncludeFontPadding(false);
            t.setPadding(0, u(3), 0, u(3));
            return t;
        }
    }
}
