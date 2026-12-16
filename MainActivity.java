package com.vrsoundboard.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.*;

public class MainActivity extends Activity {
    private final int BG = Color.rgb(16,17,22), PANEL = Color.rgb(28,30,39), PURPLE = Color.rgb(124,92,255);
    private LinearLayout root, categoryRow, soundGrid;
    private TextView deviceStatus, nowPlaying;
    private SeekBar volumeBar;
    private String category = "All";
    private float masterVolume = 0.8f;
    private final ArrayList<Sound> sounds = new ArrayList<>();
    private final HashSet<String> favorites = new HashSet<>();
    private final ArrayList<MediaPlayer> players = new ArrayList<>();
    private SharedPreferences prefs;
    private AudioDeviceInfo usbOutput;

    static class Sound {
        String id, name, category, uri;
        int rawId;
        Sound(String i, String n, String c, int r, String u) { id=i; name=n; category=c; rawId=r; uri=u; }
    }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        prefs = getSharedPreferences("vr_soundboard", MODE_PRIVATE);
        masterVolume = prefs.getInt("volume", 80) / 100f;
        loadSaved();
        addBuiltins();
        detectUsb();
        buildUi();
    }

    private void addBuiltins() {
        sounds.add(new Sound("airhorn","Airhorn","Airhorns",R.raw.airhorn,null));
        sounds.add(new Sound("boing","Boing","Cartoon",R.raw.boing,null));
        sounds.add(new Sound("laser","Laser Zap","Effects",R.raw.laser,null));
        sounds.add(new Sound("scratch","Record Scratch","Memes",R.raw.scratch,null));
        sounds.add(new Sound("pop","Cartoon Pop","Cartoon",R.raw.pop,null));
        sounds.add(new Sound("rimshot","Ba-dum Tss","Memes",R.raw.rimshot,null));
        sounds.add(new Sound("applause","Applause","Reactions",R.raw.applause,null));
    }

    private void loadSaved() {
        try {
            JSONArray a = new JSONArray(prefs.getString("imports","[]"));
            for (int i=0;i<a.length();i++) {
                JSONObject o=a.getJSONObject(i);
                sounds.add(new Sound(o.getString("id"),o.getString("name"),"Imported",0,o.getString("uri")));
            }
            JSONArray f = new JSONArray(prefs.getString("favorites","[]"));
            for (int i=0;i<f.length();i++) favorites.add(f.getString(i));
        } catch(Exception ignored) {}
    }

    private void save() {
        try {
            JSONArray a=new JSONArray(), f=new JSONArray();
            for (Sound s:sounds) if (s.uri!=null) {
                JSONObject o=new JSONObject(); o.put("id",s.id); o.put("name",s.name); o.put("uri",s.uri); a.put(o);
            }
            for(String id:favorites) f.put(id);
            prefs.edit().putString("imports",a.toString()).putString("favorites",f.toString())
                .putInt("volume",(int)(masterVolume*100)).apply();
        } catch(Exception ignored) {}
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t=new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if(bold) t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        return t;
    }
    private GradientDrawableLike bg(int color, int radius) { return new GradientDrawableLike(color,radius); }
    private static class GradientDrawableLike extends android.graphics.drawable.GradientDrawable {
        GradientDrawableLike(int color,int radius){setColor(color);setCornerRadius(radius);}
    }
    private LinearLayout column() { LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout row() { LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    private LinearLayout.LayoutParams lp(int w,int h) { return new LinearLayout.LayoutParams(w,h); }

    private void buildUi() {
        root=column(); root.setBackgroundColor(BG); root.setPadding(26,18,26,18);
        setContentView(root);

        LinearLayout top=row();
        TextView title=text("VR SOUNDBOARD",26,Color.WHITE,true);
        top.addView(title,new LinearLayout.LayoutParams(0, -2, 1));
        TextView add=text("+  IMPORT SOUND",14,Color.WHITE,true);
        add.setGravity(Gravity.CENTER); add.setPadding(18,13,18,13); add.setBackground(bg(PURPLE,22));
        add.setOnClickListener(v->pickSound()); top.addView(add);
        root.addView(top);

        deviceStatus=text("",13,Color.LTGRAY,false);
        LinearLayout.LayoutParams statusLp=lp(-1,-2); statusLp.topMargin=8; root.addView(deviceStatus,statusLp);
        nowPlaying=text("Choose a sound to play",14,Color.rgb(177,179,192),false);
        LinearLayout.LayoutParams nowLp=lp(-1,-2); nowLp.topMargin=8; root.addView(nowPlaying,nowLp);

        LinearLayout controls=row(); controls.setPadding(0,10,0,10);
        TextView vol=text("MASTER VOLUME",12,Color.LTGRAY,true); controls.addView(vol);
        volumeBar=new SeekBar(this); volumeBar.setMax(100); volumeBar.setProgress((int)(masterVolume*100));
        LinearLayout.LayoutParams seekLp=new LinearLayout.LayoutParams(0,48,1); seekLp.leftMargin=12; seekLp.rightMargin=16;
        controls.addView(volumeBar,seekLp);
        volumeBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int p,boolean u){masterVolume=p/100f;}
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){save();}
        });
        TextView stop=text("STOP ALL",12,Color.WHITE,true); stop.setGravity(Gravity.CENTER);
        stop.setPadding(16,12,16,12); stop.setBackground(bg(Color.rgb(65,40,48),18));
        stop.setOnClickListener(v->stopAll()); controls.addView(stop);
        root.addView(controls);

        HorizontalScrollView hsv=new HorizontalScrollView(this); hsv.setHorizontalScrollBarEnabled(false);
        categoryRow=row(); hsv.addView(categoryRow); root.addView(hsv);
        soundGrid=new LinearLayout(this); soundGrid.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(false); scroll.addView(soundGrid);
        LinearLayout.LayoutParams scrollLp=new LinearLayout.LayoutParams(-1,0,1); scrollLp.topMargin=14; root.addView(scroll,scrollLp);
        renderCategories();
    }

    private void detectUsb() {
        AudioManager am=(AudioManager)getSystemService(AUDIO_SERVICE);
        usbOutput=null;
        for(AudioDeviceInfo d:am.getDevices(AudioManager.GET_DEVICES_OUTPUTS))
            if(d.getType()==AudioDeviceInfo.TYPE_USB_DEVICE || d.getType()==AudioDeviceInfo.TYPE_USB_HEADSET) { usbOutput=d; break; }
    }
    private void refreshStatus() {
        detectUsb();
        deviceStatus.setText(usbOutput==null
            ? "OUTPUT: QUEST AUDIO  •  USB AUDIO DEVICE NOT DETECTED"
            : "OUTPUT: USB AUDIO DEVICE DETECTED  •  MIC MIXING REQUIRES COMPATIBLE EXTERNAL HARDWARE");
    }

    private void renderCategories() {
        categoryRow.removeAllViews();
        String[] cats={"All","Favorites","Memes","Airhorns","Cartoon","Reactions","Effects","Imported"};
        for(String c:cats) {
            TextView chip=text(c,13,category.equals(c)?Color.WHITE:Color.LTGRAY,true);
            chip.setPadding(17,11,17,11); chip.setGravity(Gravity.CENTER);
            chip.setBackground(bg(category.equals(c)?PURPLE:PANEL,22));
            LinearLayout.LayoutParams p=lp(-2,-2); p.rightMargin=8; categoryRow.addView(chip,p);
            chip.setOnClickListener(v->{category=c; renderCategories(); renderSounds();});
        }
        renderSounds();
    }

    private void renderSounds() {
        soundGrid.removeAllViews();
        ArrayList<Sound> visible=new ArrayList<>();
        for(Sound s:sounds) {
            if(category.equals("All") || (category.equals("Favorites")&&favorites.contains(s.id)) || s.category.equals(category)) visible.add(s);
        }
        for(int i=0;i<visible.size();i+=3) {
            LinearLayout r=row(); LinearLayout.LayoutParams rp=lp(-1,-2); rp.bottomMargin=10; soundGrid.addView(r,rp);
            for(int j=i;j<Math.min(i+3,visible.size());j++) {
                Sound s=visible.get(j);
                LinearLayout tile=column(); tile.setGravity(Gravity.CENTER); tile.setPadding(8,15,8,15);
                tile.setBackground(bg(PANEL,18));
                LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,112,1); tp.rightMargin=10; r.addView(tile,tp);
                TextView icon=text("▶",22,Color.WHITE,true); icon.setGravity(Gravity.CENTER); tile.addView(icon);
                TextView name=text(s.name,14,Color.WHITE,true); name.setGravity(Gravity.CENTER); tile.addView(name);
                TextView fav=text(favorites.contains(s.id)?"★":"☆",18,Color.rgb(255,205,90),true);
                fav.setGravity(Gravity.CENTER); tile.addView(fav);
                tile.setOnClickListener(v->play(s));
                fav.setOnClickListener(v->{if(!favorites.add(s.id))favorites.remove(s.id);save();renderSounds();});
            }
        }
        if(visible.isEmpty()) {
            TextView empty=text("No sounds here yet. Import an audio file to get started.",15,Color.LTGRAY,false);
            empty.setPadding(8,28,8,8); soundGrid.addView(empty);
        }
    }

    private void play(Sound s) {
        try {
            MediaPlayer p = s.rawId!=0 ? MediaPlayer.create(this,s.rawId) : MediaPlayer.create(this,Uri.parse(s.uri));
            if(p==null){nowPlaying.setText("Couldn't open "+s.name);return;}
            if(usbOutput!=null) p.setPreferredDevice(usbOutput);
            p.setVolume(masterVolume,masterVolume);
            players.add(p);
            p.setOnCompletionListener(mp->{players.remove(mp);mp.release();});
            p.start(); nowPlaying.setText("NOW PLAYING: "+s.name);
        } catch(Exception e) { nowPlaying.setText("Playback error: "+s.name); }
    }

    private void stopAll() {
        for(MediaPlayer p:new ArrayList<>(players)){try{p.stop();}catch(Exception ignored){} try{p.release();}catch(Exception ignored){}}
        players.clear(); nowPlaying.setText("Playback stopped");
    }

    private void pickSound() {
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("audio/*"); i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i,42);
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==42 && resultCode==RESULT_OK && data!=null) {
            Uri u=data.getData();
            try {
                getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);
                String name="Imported sound";
                android.database.Cursor c=getContentResolver().query(u,null,null,null,null);
                if(c!=null){int ix=c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);if(c.moveToFirst()&&ix>=0)name=c.getString(ix);c.close();}
                String id="import_"+UUID.randomUUID();
                sounds.add(new Sound(id,name,"Imported",0,u.toString())); save();
                category="Imported"; renderCategories();
            } catch(Exception e) { nowPlaying.setText("Import failed"); }
        }
    }
    @Override protected void onResume(){super.onResume(); if(deviceStatus!=null)refreshStatus();}
    @Override protected void onDestroy(){stopAll();super.onDestroy();}
}
