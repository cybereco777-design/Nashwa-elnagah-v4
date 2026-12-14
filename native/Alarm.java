package com.cybertech.islamictasks;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import androidx.core.app.NotificationCompat;
import com.getcapacitor.*;
import com.getcapacitor.annotation.CapacitorPlugin;
import org.json.*;

public class Alarm {
  static PendingIntent fire(Context c, JSONObject a) {
    Intent i = new Intent(c, Receiver.class).putExtra("a", a.toString());
    return PendingIntent.getBroadcast(c, a.optInt("id"), i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
  }
  static void schedule(Context c, JSONObject a) {
    if (a.optLong("at") <= System.currentTimeMillis()) return;
    AlarmManager m = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
    PendingIntent show = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
    try { m.setAlarmClock(new AlarmManager.AlarmClockInfo(a.optLong("at"), show), fire(c, a)); }
    catch (SecurityException e) { m.set(AlarmManager.RTC_WAKEUP, a.optLong("at"), fire(c, a)); }
  }
  static SharedPreferences prefs(Context c) { return c.getSharedPreferences("alarms", 0); }
  static void replace(Context c, JSONArray next) {
    try {
      AlarmManager m = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
      JSONArray old = new JSONArray(prefs(c).getString("list", "[]"));
      for (int i = 0; i < old.length(); i++) m.cancel(fire(c, old.getJSONObject(i)));
      for (int i = 0; i < next.length(); i++) schedule(c, next.getJSONObject(i));
      prefs(c).edit().putString("list", next.toString()).apply();
    } catch (JSONException e) {}
  }

  @CapacitorPlugin(name = "Alarm")
  public static class Bridge extends Plugin {
    @PluginMethod public void set(PluginCall call) {
      replace(getContext(), call.getArray("list", new JSArray()));
      call.resolve();
    }
    @PluginMethod public void open(PluginCall call) {
      String what = call.getString("what", "");
      Intent i = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
      if (what.equals("screen") && Build.VERSION.SDK_INT >= 34)
        i = new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:" + getContext().getPackageName()));
      try { getActivity().startActivity(i); call.resolve(); } catch (Exception e) { call.reject("unavailable"); }
    }
  }

  public static class Receiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent in) {
      String a = in.getStringExtra("a");
      if (a != null) {
        Intent s = new Intent(c, Ring.class).putExtra("a", a);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(s); else c.startService(s);
      } else { // بعد إعادة التشغيل
        try {
          JSONArray l = new JSONArray(prefs(c).getString("list", "[]"));
          for (int i = 0; i < l.length(); i++) schedule(c, l.getJSONObject(i));
        } catch (JSONException e) {}
      }
    }
  }

  public static class Ring extends Service {
    static Screen screen;
    MediaPlayer player;
    JSONObject cur = new JSONObject();
    final Handler timer = new Handler(Looper.getMainLooper());
    @Override public IBinder onBind(Intent i) { return null; }
    @Override public int onStartCommand(Intent in, int flags, int startId) {
      String act = in == null ? null : in.getAction();
      if ("stop".equals(act) || "snooze".equals(act)) {
        if ("snooze".equals(act)) try {
          JSONObject n = new JSONObject(cur.toString());
          n.put("id", 100000 + cur.optInt("id") % 100000);
          n.put("at", System.currentTimeMillis() + cur.optInt("snooze", 10) * 60000L);
          schedule(this, n);
        } catch (JSONException e) {}
        stopSelf();
        return START_NOT_STICKY;
      }
      try { cur = new JSONObject(in.getStringExtra("a")); } catch (Exception e) {}
      if (Build.VERSION.SDK_INT >= 26) {
        NotificationChannel ch = new NotificationChannel("ring", "المنبه", NotificationManager.IMPORTANCE_HIGH);
        ch.setSound(null, null);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
      }
      PendingIntent full = PendingIntent.getActivity(this, 1, new Intent(this, Screen.class)
        .putExtra("title", cur.optString("title")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
      startForeground(7, new NotificationCompat.Builder(this, "ring")
        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle(cur.optString("title"))
        .setPriority(NotificationCompat.PRIORITY_MAX).setCategory(NotificationCompat.CATEGORY_ALARM)
        .setFullScreenIntent(full, true).setContentIntent(full)
        .addAction(0, "إيقاف", action("stop")).addAction(0, "تأجيل", action("snooze")).build());
      release();
      int res = getResources().getIdentifier(cur.optString("sound"), "raw", getPackageName());
      Uri uri = res != 0 ? Uri.parse("android.resource://" + getPackageName() + "/" + res)
        : RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
      try {
        player = new MediaPlayer();
        player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
        player.setDataSource(this, uri);
        player.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);
        player.setLooping(!cur.optBoolean("once"));
        player.prepare();
        player.start();
      } catch (Exception e) {}
      Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
      v.vibrate(new long[] {0, 600, 600}, 0);
      timer.removeCallbacksAndMessages(null);
      timer.postDelayed(this::stopSelf, 120000);
      return START_NOT_STICKY;
    }
    PendingIntent action(String a) {
      return PendingIntent.getService(this, a.hashCode(), new Intent(this, Ring.class).setAction(a), PendingIntent.FLAG_IMMUTABLE);
    }
    void release() { if (player != null) { player.release(); player = null; } }
    @Override public void onDestroy() {
      release();
      timer.removeCallbacksAndMessages(null);
      ((Vibrator) getSystemService(VIBRATOR_SERVICE)).cancel();
      if (screen != null) screen.finish();
    }
  }

  public static class Screen extends Activity {
    @Override protected void onCreate(Bundle b) {
      super.onCreate(b);
      Ring.screen = this;
      getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
      LinearLayout box = new LinearLayout(this);
      box.setOrientation(LinearLayout.VERTICAL);
      box.setGravity(Gravity.CENTER);
      box.setPadding(60, 60, 60, 60);
      box.setBackgroundColor(Color.rgb(5, 46, 22));
      TextView t = new TextView(this);
      t.setText("⏰\n" + getIntent().getStringExtra("title"));
      t.setTextSize(32);
      t.setTextColor(Color.WHITE);
      t.setGravity(Gravity.CENTER);
      t.setPadding(0, 0, 0, 100);
      box.addView(t);
      button(box, "تأجيل", "snooze");
      button(box, "إيقاف", "stop");
      setContentView(box);
    }
    void button(LinearLayout box, String label, String act) {
      Button x = new Button(this);
      x.setText(label);
      x.setTextSize(26);
      x.setPadding(0, 40, 0, 40);
      x.setOnClickListener(v -> { startService(new Intent(this, Ring.class).setAction(act)); finish(); });
      box.addView(x, new LinearLayout.LayoutParams(-1, -2));
    }
    @Override protected void onDestroy() { if (Ring.screen == this) Ring.screen = null; super.onDestroy(); }
  }
}
