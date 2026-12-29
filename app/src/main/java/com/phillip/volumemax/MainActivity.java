package com.phillip.volumemax;
import android.app.*; import android.content.*; import android.graphics.*; import android.graphics.drawable.GradientDrawable; import android.media.AudioManager; import android.os.*; import android.provider.Settings; import android.text.InputType; import android.view.*; import android.widget.*;
import org.json.JSONArray; import org.json.JSONObject;
import java.text.DateFormat; import java.util.Date;
public class MainActivity extends Activity {
  AudioManager am; LinearLayout root; TextView status, boostLbl, lastSavedLbl; LinearLayout presetList;
  final int[] streams = {AudioManager.STREAM_MUSIC, AudioManager.STREAM_RING, AudioManager.STREAM_NOTIFICATION, AudioManager.STREAM_ALARM, AudioManager.STREAM_VOICE_CALL};
  final String[] names = {"Media","Ring","Notifications","Alarm","Calls"};
  SeekBar[] bars = new SeekBar[5]; TextView[] lbls = new TextView[5];
  SeekBar boostBar, bassBar, midBar, trebleBar; TextView bassLbl, midLbl, trebleLbl;
  boolean restoring = false;
  static final String VERSION = "1.3";
  int dp(int v){ return (int)(v*getResources().getDisplayMetrics().density); }
  SharedPreferences prefs(){ return BoostService.prefs(this); }
  TextView text(String s,int sp,int color){ TextView t=new TextView(this); t.setText(s); t.setTextSize(sp); t.setTextColor(color); t.setPadding(0,dp(6),0,dp(6)); return t; }
  Button button(String label,int sp,int color){ Button b=new Button(this); b.setText(label); b.setTextSize(sp); b.setTextColor(Color.WHITE); b.setAllCaps(false); b.setTypeface(Typeface.DEFAULT_BOLD);
    GradientDrawable g=new GradientDrawable(); g.setCornerRadius(dp(18)); g.setColor(color); b.setBackground(g); return b; }
  protected void onCreate(Bundle b){
    super.onCreate(b); am = getSystemService(AudioManager.class);
    getWindow().setStatusBarColor(0xFF0D0F14);
    ScrollView sv = new ScrollView(this); sv.setBackgroundColor(0xFF0D0F14);
    root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(20),dp(24),dp(20),dp(40)); sv.addView(root);
    root.addView(text("Volume Max",30,Color.WHITE));
    TextView warn = text("⚠ Warning: very high volume can damage your hearing and your phone's speakers. Turn it down if audio distorts or crackles.",15,0xFFFFD54F);
    GradientDrawable wb=new GradientDrawable(); wb.setColor(0xFF3A2A00); wb.setCornerRadius(dp(12)); warn.setBackground(wb); warn.setPadding(dp(14),dp(12),dp(14),dp(12)); root.addView(warn);
    Button max = new Button(this); max.setText("MAX ALL"); max.setTextSize(32); max.setTextColor(Color.WHITE); max.setTypeface(Typeface.DEFAULT_BOLD);
    GradientDrawable mb=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFFFF3D00,0xFF7B1FA2}); mb.setCornerRadius(dp(24)); max.setBackground(mb);
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(130)); lp.setMargins(0,dp(18),0,dp(10)); root.addView(max,lp);
    status = text("",15,0xFF80CBC4); root.addView(status);
    max.setOnClickListener(v -> maxAll());
    for (int i=0;i<5;i++){ final int idx=i; lbls[i]=text("",18,Color.WHITE); root.addView(lbls[i]);
      SeekBar s=new SeekBar(this); s.setMax(am.getStreamMaxVolume(streams[i])); s.setMinimumHeight(dp(40)); bars[i]=s; root.addView(s,new LinearLayout.LayoutParams(-1,dp(48)));
      s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
        public void onProgressChanged(SeekBar sb,int p,boolean user){ if(user) setVol(idx,p); updateLbl(idx); }
        public void onStartTrackingTouch(SeekBar sb){} public void onStopTrackingTouch(SeekBar sb){ if(!restoring) autoSave(); } }); }
    root.addView(text("Boost (beyond normal max)",22,0xFFFF8A65));
    boostLbl = text("Boost: off",18,Color.WHITE); root.addView(boostLbl);
    boostBar=new SeekBar(this); boostBar.setMax(100); root.addView(boostBar,new LinearLayout.LayoutParams(-1,dp(48)));
    boostBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
      public void onProgressChanged(SeekBar sb,int p,boolean u){ boostLbl.setText(p==0?"Boost: off":"Boost: +"+p+"%"); if(u && !restoring){ prefs().edit().putInt("gain",p*20).apply(); autoSave(); } }
      public void onStartTrackingTouch(SeekBar sb){} public void onStopTrackingTouch(SeekBar sb){ prefs().edit().putInt("gain",sb.getProgress()*20).apply(); sync(); if(!restoring) autoSave(); } });
    root.addView(text("Bass",22,0xFFFF8A65));
    bassLbl = text("",18,Color.WHITE); root.addView(bassLbl);
    bassBar=new SeekBar(this); bassBar.setMax(100); root.addView(bassBar,new LinearLayout.LayoutParams(-1,dp(48)));
    bassBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
      public void onProgressChanged(SeekBar sb,int p,boolean u){ bassLbl.setText("Bass: "+(p==0?"off":p+"%")); if(u && !restoring){ prefs().edit().putInt("bass",p).apply(); autoSave(); } }
      public void onStartTrackingTouch(SeekBar sb){} public void onStopTrackingTouch(SeekBar sb){ prefs().edit().putInt("bass",sb.getProgress()).apply(); sync(); if(!restoring) autoSave(); } });
    midBar = sliderDb("Mid (clarity, 1-3 kHz)","mid"); trebleBar = sliderDb("Treble (sparkle, 6 kHz+)","treble");
    root.addView(text("Sound preset",22,0xFFFF8A65));
    LinearLayout row=new LinearLayout(this); root.addView(row,new LinearLayout.LayoutParams(-1,dp(76)));
    for(int pi=0;pi<3;pi++){ final int idx=pi; Button pb=new Button(this); pb.setText(pi==2?"Warm & Crisp ★":BoostService.PRESETS[pi]); pb.setTextSize(15); pb.setTextColor(Color.WHITE); pb.setAllCaps(false);
      LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(0,-1,1f); bl.setMargins(dp(3),0,dp(3),0); row.addView(pb,bl); presetBtns[pi]=pb;
      pb.setOnClickListener(v -> { prefs().edit().putInt("preset",idx).apply(); stylePresets(); sync(); autoSave(); }); }
    root.addView(text("★ Recommended. Warm & Crisp gives a warm, round low end, cuts the mud around 250-400 Hz, and adds clear mids and crisp highs that aren't harsh. Warm is softer and darker. The Mid and Treble sliders adjust on top of the preset you pick, and a limiter with built-in headroom keeps it from distorting.",13,0xFF9E9E9E));

    // ---- Save settings ----
    root.addView(text("Save your settings",22,0xFFFF8A65));
    Button save = new Button(this); save.setText("💾  SAVE SETTINGS"); save.setTextSize(24); save.setTextColor(Color.WHITE); save.setTypeface(Typeface.DEFAULT_BOLD);
    GradientDrawable sb2=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFF00897B,0xFF1B5E20}); sb2.setCornerRadius(dp(20)); save.setBackground(sb2);
    LinearLayout.LayoutParams slp=new LinearLayout.LayoutParams(-1,dp(84)); slp.setMargins(0,dp(8),0,dp(4)); root.addView(save,slp);
    save.setOnClickListener(v -> { saveAll(); Toast.makeText(this,"Settings saved",Toast.LENGTH_SHORT).show(); });
    lastSavedLbl = text("",15,0xFF80CBC4); root.addView(lastSavedLbl);
    root.addView(text("Your settings are also saved automatically every time you change something, so they come back when you open the app again.",13,0xFF9E9E9E));

    // ---- Presets ----
    root.addView(text("My presets",22,0xFFFF8A65));
    Button saveAs = button("＋  Save as preset",20,0xFF3949AB);
    LinearLayout.LayoutParams alp=new LinearLayout.LayoutParams(-1,dp(64)); alp.setMargins(0,dp(8),0,dp(8)); root.addView(saveAs,alp);
    saveAs.setOnClickListener(v -> askPresetName());
    presetList = new LinearLayout(this); presetList.setOrientation(LinearLayout.VERTICAL); root.addView(presetList);
    showPresets();

    root.addView(text("Boost, bass and EQ work on most phones, but some (including some Motorola models) ignore effects on the whole-phone output. If the app says one isn't supported, that effect can't work on your phone. They run as a notification so they keep working in other apps. Tap \"Stop all\" in the notification to turn everything off.",13,0xFF9E9E9E));
    TextView ver = text("App version v"+VERSION,13,0xFF757575); ver.setGravity(Gravity.CENTER); root.addView(ver);
    setContentView(sv);

    restoreVolumes();
    refreshEffectUi();
    showLastSaved();
    if (Build.VERSION.SDK_INT>=33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
    if (BoostService.anyOn(this)) sync();
  }
  protected void onResume(){ super.onResume(); if(bars[0]==null) return; for(int i=0;i<5;i++){ bars[i].setProgress(am.getStreamVolume(streams[i])); updateLbl(i);} if(boostBar!=null){ refreshEffectUi(); showLastSaved(); } }
  protected void onPause(){ super.onPause(); if(bars[0]!=null && prefs().contains("savedAt")) saveVolumesOnly(); }

  // ---------- saving ----------
  void saveVolumesOnly(){ SharedPreferences.Editor e=prefs().edit(); for(int i=0;i<5;i++) e.putInt("vol"+i, am.getStreamVolume(streams[i])); e.apply(); }
  void saveAll(){
    SharedPreferences.Editor e=prefs().edit();
    for(int i=0;i<5;i++) e.putInt("vol"+i, am.getStreamVolume(streams[i]));
    e.putInt("gain", boostBar.getProgress()*20).putInt("bass", bassBar.getProgress())
     .putInt("mid", midBar.getProgress()-6).putInt("treble", trebleBar.getProgress()-6).putInt("preset", BoostService.preset(this));
    e.putLong("savedAt", System.currentTimeMillis()).commit();
    showLastSaved();
  }
  void autoSave(){ saveAll(); }
  void showLastSaved(){ long t=prefs().getLong("savedAt",0);
    lastSavedLbl.setText(t==0 ? "Last saved: not yet" : "Last saved: "+DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(t))); }
  void restoreVolumes(){
    SharedPreferences p=prefs(); if(!p.contains("vol0")) return;
    restoring=true;
    for(int i=0;i<5;i++){ int v=p.getInt("vol"+i,-1); if(v>=0) setVol(i, Math.min(v, am.getStreamMaxVolume(streams[i]))); }
    restoring=false;
  }
  // Put the sliders, labels and mode buttons back in line with what is saved.
  void refreshEffectUi(){
    SharedPreferences p=prefs(); restoring=true;
    boostBar.setProgress(p.getInt("gain",0)/20); bassBar.setProgress(p.getInt("bass",0));
    midBar.setProgress(p.getInt("mid",0)+6); trebleBar.setProgress(p.getInt("treble",0)+6);
    restoring=false;
    int bp=boostBar.getProgress(); boostLbl.setText(bp==0?"Boost: off":"Boost: +"+bp+"%");
    bassLbl.setText("Bass: "+(bassBar.getProgress()==0?"off":bassBar.getProgress()+"%"));
    showDb(midLbl,"Mid (clarity, 1-3 kHz)",midBar.getProgress()-6); showDb(trebleLbl,"Treble (sparkle, 6 kHz+)",trebleBar.getProgress()-6);
    stylePresets();
  }
  void showDb(TextView l,String name,int d){ l.setText(name+": "+(d>0?"+":"")+d+" dB"); }

  // ---------- presets (JSON in SharedPreferences) ----------
  JSONArray presets(){ try { return new JSONArray(prefs().getString("presets","[]")); } catch (Exception e) { return new JSONArray(); } }
  void writePresets(JSONArray a){ prefs().edit().putString("presets", a.toString()).commit(); }
  void askPresetName(){
    final EditText in=new EditText(this); in.setHint("Preset name, e.g. Music"); in.setSingleLine(true); in.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
    FrameLayout box=new FrameLayout(this); FrameLayout.LayoutParams fl=new FrameLayout.LayoutParams(-1,-2); fl.setMargins(dp(20),dp(8),dp(20),0); box.addView(in,fl);
    new AlertDialog.Builder(this).setTitle("Save as preset").setMessage("Give this preset a name. It will remember all your volume sliders, Bass, Mid, Treble, Boost and sound mode.").setView(box)
      .setPositiveButton("Save",(d,w) -> { String n=in.getText().toString().trim(); if(n.isEmpty()){ Toast.makeText(this,"Please type a name",Toast.LENGTH_SHORT).show(); return; } savePreset(n); })
      .setNegativeButton("Cancel",null).show();
  }
  void savePreset(String name){
    try {
      JSONArray a=presets(); JSONObject o=new JSONObject();
      o.put("name",name); JSONArray vols=new JSONArray(); for(int i=0;i<5;i++) vols.put(am.getStreamVolume(streams[i])); o.put("vols",vols);
      o.put("gain",boostBar.getProgress()*20); o.put("bass",bassBar.getProgress()); o.put("mid",midBar.getProgress()-6); o.put("treble",trebleBar.getProgress()-6);
      o.put("mode",BoostService.preset(this)); o.put("savedAt",System.currentTimeMillis());
      int same=-1; for(int i=0;i<a.length();i++) if(a.getJSONObject(i).optString("name").equalsIgnoreCase(name)) same=i;
      if(same>=0) a.put(same,o); else a.put(o);
      writePresets(a); showPresets();
      Toast.makeText(this,(same>=0?"Preset updated: ":"Preset saved: ")+name,Toast.LENGTH_SHORT).show();
    } catch (Exception e) { Toast.makeText(this,"Could not save the preset",Toast.LENGTH_SHORT).show(); }
  }
  String describe(JSONObject o){
    StringBuilder s=new StringBuilder();
    JSONArray v=o.optJSONArray("vols");
    if(v!=null) for(int i=0;i<5 && i<v.length();i++){ int mx=am.getStreamMaxVolume(streams[i]); s.append(names[i]).append(" ").append(v.optInt(i)).append("/").append(mx).append(i<4?" · ":"\n"); }
    int g=o.optInt("gain",0)/20, bs=o.optInt("bass",0), md=o.optInt("mid",0), tr=o.optInt("treble",0), md2=o.optInt("mode",2);
    s.append("Boost ").append(g==0?"off":"+"+g+"%").append(" · Bass ").append(bs==0?"off":bs+"%").append("\n");
    s.append("Mid ").append(md>0?"+":"").append(md).append(" dB · Treble ").append(tr>0?"+":"").append(tr).append(" dB · ").append(BoostService.PRESETS[Math.max(0,Math.min(2,md2))]);
    return s.toString();
  }
  void showPresets(){
    presetList.removeAllViews(); JSONArray a=presets();
    if(a.length()==0){ presetList.addView(text("No presets yet. Set things how you like them, then tap \"Save as preset\".",14,0xFF9E9E9E)); return; }
    for(int i=0;i<a.length();i++){
      final JSONObject o=a.optJSONObject(i); if(o==null) continue; final String name=o.optString("name","Preset");
      LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setPadding(dp(14),dp(10),dp(14),dp(12));
      GradientDrawable cg=new GradientDrawable(); cg.setColor(0xFF1A1D24); cg.setCornerRadius(dp(14)); card.setBackground(cg);
      TextView nm=text(name,19,Color.WHITE); nm.setTypeface(Typeface.DEFAULT_BOLD); card.addView(nm);
      card.addView(text(describe(o),14,0xFFB0BEC5));
      LinearLayout br=new LinearLayout(this);
      Button load=button("Load",17,0xFFE65100), del=button("Delete",17,0xFF4A1C1C);
      LinearLayout.LayoutParams b1=new LinearLayout.LayoutParams(0,dp(52),1f); b1.setMargins(0,0,dp(6),0); br.addView(load,b1);
      LinearLayout.LayoutParams b2=new LinearLayout.LayoutParams(0,dp(52),1f); b2.setMargins(dp(6),0,0,0); br.addView(del,b2);
      load.setOnClickListener(v -> loadPreset(o)); del.setOnClickListener(v -> confirmDelete(name));
      card.addView(br);
      LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(-1,-2); cl.setMargins(0,dp(6),0,dp(6)); presetList.addView(card,cl);
    }
  }
  void loadPreset(JSONObject o){
    String name=o.optString("name","Preset");
    StringBuilder skipped=new StringBuilder();
    JSONArray v=o.optJSONArray("vols");
    restoring=true;
    if(v!=null) for(int i=0;i<5 && i<v.length();i++){ if(!setVol(i, Math.min(v.optInt(i), am.getStreamMaxVolume(streams[i])))) skipped.append(names[i]).append(", "); bars[i].setProgress(am.getStreamVolume(streams[i])); updateLbl(i); }
    restoring=false;
    prefs().edit().putInt("gain",o.optInt("gain",0)).putInt("bass",o.optInt("bass",0)).putInt("mid",o.optInt("mid",0)).putInt("treble",o.optInt("treble",0))
      .putInt("preset",Math.max(0,Math.min(2,o.optInt("mode",2)))).apply();
    refreshEffectUi();
    sync(); saveAll();
    if(skipped.length()==0) status.setText("Loaded preset: "+name+" ✔");
    else { status.setText("Loaded preset: "+name+". Do Not Disturb blocked: "+skipped.substring(0,skipped.length()-2)+"."); }
    Toast.makeText(this,"Loaded preset: "+name,Toast.LENGTH_SHORT).show();
  }
  void confirmDelete(final String name){
    new AlertDialog.Builder(this).setTitle("Delete preset?").setMessage("Delete \""+name+"\"? This can't be undone.")
      .setPositiveButton("Delete",(d,w) -> { JSONArray a=presets(), n=new JSONArray();
        for(int i=0;i<a.length();i++){ JSONObject o=a.optJSONObject(i); if(o!=null && !o.optString("name").equals(name)) n.put(o); }
        writePresets(n); showPresets(); Toast.makeText(this,"Preset deleted: "+name,Toast.LENGTH_SHORT).show(); })
      .setNegativeButton("Cancel",null).show();
  }

  void updateLbl(int i){ lbls[i].setText(names[i]+": "+am.getStreamVolume(streams[i])+" / "+am.getStreamMaxVolume(streams[i])); }
  boolean setVol(int i,int v){ try{ am.setStreamVolume(streams[i],v,0); return true;}catch(SecurityException e){ return false; } }
  void maxAll(){
    StringBuilder skipped=new StringBuilder();
    for(int i=0;i<5;i++){ if(!setVol(i,am.getStreamMaxVolume(streams[i]))) skipped.append(names[i]).append(", "); bars[i].setProgress(am.getStreamVolume(streams[i])); updateLbl(i); }
    autoSave();
    if(skipped.length()==0){ status.setText("All volumes set to max ✔"); return; }
    status.setText("Maxed what I could. Do Not Disturb blocked: "+skipped.substring(0,skipped.length()-2)+". Tap here to allow access, or turn off Do Not Disturb.");
    status.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)));
  }
  Button[] presetBtns=new Button[3];
  void stylePresets(){ int cur=BoostService.preset(this); for(int i=0;i<3;i++){ GradientDrawable g=new GradientDrawable(); g.setCornerRadius(dp(18)); g.setColor(i==cur?0xFFE65100:0xFF2A2D35); presetBtns[i].setBackground(g);} }
  SeekBar sliderDb(String name,final String key){
    final TextView l=text("",18,Color.WHITE); root.addView(l); SeekBar s=new SeekBar(this); s.setMax(12); s.setProgress(BoostService.prefs(this).getInt(key,0)+6);
    root.addView(s,new LinearLayout.LayoutParams(-1,dp(48)));
    if(key.equals("mid")) midLbl=l; else trebleLbl=l;
    SeekBar.OnSeekBarChangeListener ls=new SeekBar.OnSeekBarChangeListener(){
      public void onProgressChanged(SeekBar sb,int p,boolean u){ int d=p-6; l.setText(name+": "+(d>0?"+":"")+d+" dB"); if(u && !restoring){ BoostService.prefs(MainActivity.this).edit().putInt(key,d).apply(); autoSave(); } }
      public void onStartTrackingTouch(SeekBar sb){} public void onStopTrackingTouch(SeekBar sb){ BoostService.prefs(MainActivity.this).edit().putInt(key,sb.getProgress()-6).apply(); sync(); if(!restoring) autoSave(); } };
    s.setOnSeekBarChangeListener(ls); ls.onProgressChanged(s,s.getProgress(),false); return s; }
  void sync(){
    Intent i=new Intent(this,BoostService.class);
    if(!BoostService.anyOn(this)){ startService(i); status.setText("All effects are off"); return; }
    startForegroundService(i);
    new Handler(Looper.getMainLooper()).postDelayed(() -> { StringBuilder m=new StringBuilder();
      if(BoostService.errBoost!=null) m.append("Boost unsupported on this phone. ");
      if(BoostService.errBass!=null) m.append("Bass unsupported on this phone. ");
      if(BoostService.errWarm!=null) m.append("EQ (Mid, Treble and presets) unsupported on this phone. ");
      status.setText(m.length()==0?"Effects on ✔":m.toString().trim()); },700);
  }
}
