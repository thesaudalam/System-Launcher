package com.mylauncher;

import android.app.Activity;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private final List<ResolveInfo> apps = new ArrayList<>();
    private LinearLayout home, drawer, dock;
    private GridView homeGrid, allGrid;
    private EditText search;
    private float downX, downY;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        FrameLayout root = new FrameLayout(this);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF1B2A6B, 0xFF6A5ACD, 0xFFE8927C}));
        FrameLayout safe = new FrameLayout(this);
        safe.setFitsSystemWindows(true);
        root.addView(safe);

        home = column();
        TextClock time = clock("h:mm", 64);
        home.addView(time);
        home.addView(clock("EEEE, d MMMM", 16));
        homeGrid = grid();
        home.addView(homeGrid, new LinearLayout.LayoutParams(-1, 0, 1));
        TextView hint = text("⌃  All apps", 14);
        hint.setPadding(0, dp(8), 0, dp(8));
        hint.setOnClickListener(v -> showDrawer(true));
        home.addView(hint);
        dock = new LinearLayout(this);
        dock.setBackground(glass(32));
        dock.setPadding(dp(8), dp(12), dp(8), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(dp(12), 0, dp(12), dp(12));
        home.addView(dock, lp);
        safe.addView(home);

        drawer = column();
        drawer.setBackground(glass(28));
        search = new EditText(this);
        search.setHint("Search apps");
        search.setSingleLine();
        search.setTextColor(Color.WHITE);
        search.setHintTextColor(0xBBFFFFFF);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) { filter(s.toString()); }
            public void afterTextChanged(Editable e) {}
        });
        drawer.addView(search, new LinearLayout.LayoutParams(-1, dp(56)));
        allGrid = grid();
        drawer.addView(allGrid, new LinearLayout.LayoutParams(-1, 0, 1));
        drawer.setVisibility(View.GONE);
        safe.addView(drawer);
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        apps.clear();
        apps.addAll(getPackageManager().queryIntentActivities(main, 0));
        apps.removeIf(a -> a.activityInfo.packageName.equals(getPackageName()));
        apps.sort(new ResolveInfo.DisplayNameComparator(getPackageManager()));

        List<ResolveInfo> docked = new ArrayList<>();
        for (String key : new String[]{"dialer", "messag", "chrome", "camera"}) {
            for (ResolveInfo a : apps) {
                if (a.activityInfo.packageName.toLowerCase().contains(key)) { docked.add(a); break; }
            }
        }
        dock.removeAllViews();
        for (ResolveInfo a : docked) {
            dock.addView(tile(a, false), new LinearLayout.LayoutParams(0, -2, 1));
        }
        List<ResolveInfo> first = new ArrayList<>(apps);
        first.removeAll(docked);
        homeGrid.setAdapter(adapter(first.subList(0, Math.min(8, first.size()))));
        filter(search.getText().toString());
    }

    private void filter(String q) {
        List<ResolveInfo> out = new ArrayList<>();
        for (ResolveInfo a : apps) {
            if (a.loadLabel(getPackageManager()).toString().toLowerCase().contains(q.toLowerCase())) out.add(a);
        }
        allGrid.setAdapter(adapter(out));
    }

    private BaseAdapter adapter(List<ResolveInfo> list) {
        return new BaseAdapter() {
            public int getCount() { return list.size(); }
            public Object getItem(int i) { return list.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View old, ViewGroup p) { return tile(list.get(i), true); }
        };
    }

    private View tile(ResolveInfo a, boolean label) {
        LinearLayout box = column();
        ImageView icon = new ImageView(this);
        icon.setImageDrawable(a.loadIcon(getPackageManager()));
        icon.setClipToOutline(true);
        icon.setOutlineProvider(new ViewOutlineProvider() {
            public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(18));
            }
        });
        box.addView(icon, new LinearLayout.LayoutParams(dp(58), dp(58)));
        if (label) {
            TextView name = text(a.loadLabel(getPackageManager()).toString(), 12);
            name.setSingleLine();
            name.setEllipsize(TextUtils.TruncateAt.END);
            box.addView(name);
        }
        box.setOnClickListener(v -> {
            v.animate().scaleX(0.85f).scaleY(0.85f).setDuration(90).withEndAction(() -> {
                v.setScaleX(1); v.setScaleY(1);
                startActivity(new Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_LAUNCHER)
                        .setClassName(a.activityInfo.packageName, a.activityInfo.name)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            });
        });
        return box;
    }

    private void showDrawer(boolean open) {
        home.setVisibility(open ? View.GONE : View.VISIBLE);
        drawer.setVisibility(open ? View.VISIBLE : View.GONE);
        if (open) {
            drawer.setTranslationY(dp(300));
            drawer.animate().translationY(0).setDuration(250).start();
        } else {
            search.setText("");
        }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) { downX = e.getX(); downY = e.getY(); }
        if (e.getAction() == MotionEvent.ACTION_UP && home.getVisibility() == View.VISIBLE
                && downY - e.getY() > dp(100) && Math.abs(e.getX() - downX) < dp(100)) {
            showDrawer(true);
            return true;
        }
        return super.dispatchTouchEvent(e);
    }

    @Override
    public void onBackPressed() { showDrawer(false); }

    @Override
    protected void onNewIntent(Intent i) { super.onNewIntent(i); showDrawer(false); }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        return l;
    }

    private GridView grid() {
        GridView g = new GridView(this);
        g.setNumColumns(4);
        g.setVerticalSpacing(dp(20));
        g.setPadding(dp(8), dp(24), dp(8), dp(8));
        return g;
    }

    private GradientDrawable glass(int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(0x40FFFFFF);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private TextView text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private TextClock clock(String format, int size) {
        TextClock c = new TextClock(this);
        c.setFormat12Hour(format);
        c.setFormat24Hour(format.replace("h", "H"));
        c.setTextSize(size);
        c.setTextColor(Color.WHITE);
        return c;
    }
}
