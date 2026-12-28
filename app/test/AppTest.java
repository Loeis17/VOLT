package id.driveapp.ujitombol;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;
import android.content.Context; import android.content.Intent; import android.graphics.*; import android.media.*;
import android.os.*; import android.speech.tts.TextToSpeech; import android.view.*;
import java.lang.reflect.Field; import java.time.Duration;
import org.junit.*; import org.junit.runner.RunWith; import org.robolectric.*; import org.robolectric.android.controller.*;
import org.robolectric.annotation.*; import org.robolectric.shadows.*;
@RunWith(RobolectricTestRunner.class)
@Config(sdk=34)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class AppTest {
  TestService s; VolumeProvider p; AudioManager am; ServiceController<TestService> c;
  static Object get(Object o,String n)throws Exception{Field f=TestService.class.getDeclaredField(n);f.setAccessible(true);return f.get(o);}
  void go(long ms){shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms));}
  void key(int d,long ms){p.onAdjustVolume(d);go(ms);p.onAdjustVolume(0);go(50);}
  @Before public void up()throws Exception{
    Results.clear(RuntimeEnvironment.getApplication()); TestService.running=false;
    c=Robolectric.buildService(TestService.class); s=c.create().startCommand(0,1).get(); go(10);
    p=(VolumeProvider)get(s,"provider"); am=s.getSystemService(AudioManager.class);
    am.setStreamVolume(3,7,0); go(700); Results.clear(s); Keys.setSkip(s,Keys.HOLD);
    shadowOf(s.getSystemService(PowerManager.class)).setIsInteractive(false);
  }
  @After public void down(){ if(TestService.running) c.destroy(); assertFalse(TestService.running);}
  void tts()throws Exception{ TextToSpeech t=(TextToSpeech)get(s,"tts"); shadowOf(t).getOnInitListener().onInit(TextToSpeech.SUCCESS); go(10);}
  @Test public void volumeHoldTrack()throws Exception{
    key(1,100); assertEquals(8,am.getStreamVolume(3)); assertEquals(1,Results.screenOff[Results.VOL]);
    key(1,900); key(-1,900); assertEquals(1,Results.screenOff[Results.NEXT]); assertEquals(1,Results.screenOff[Results.PREV]);
    assertEquals(8,am.getStreamVolume(3)); assertEquals(0,Results.viaBackup); System.out.println(Results.report());
  }
  static android.speech.tts.Voice voice(String n,String l,boolean net){return new android.speech.tts.Voice(n,new java.util.Locale(l,"ID"),400,200,net,new java.util.HashSet<String>());}
  @Test public void voices()throws Exception{ tts();
    TextToSpeech t=(TextToSpeech)get(s,"tts");
    ShadowTextToSpeech.addVoice(voice("id-b","in",false)); ShadowTextToSpeech.addVoice(voice("id-a","id",false)); ShadowTextToSpeech.addVoice(voice("id-net","in",true)); ShadowTextToSpeech.addVoice(voice("en-a","en",false));
    java.util.List<String> n=Voices.indonesian(t); assertEquals(java.util.Arrays.asList("id-a","id-b"),n);
    assertEquals(-1,Voices.chosen(s,n)); Voices.nextVoice(s,n); assertEquals(0,Voices.chosen(s,n)); Voices.nextVoice(s,n); assertEquals(1,Voices.chosen(s,n));
    Voices.apply(s,t); assertEquals("id-b",shadowOf(t).getCurrentVoice().getName());
    int sp=Voices.speed(s); Voices.nextSpeed(s); assertNotEquals(sp,Voices.speed(s));
  }
  @Test public void privateEngineFallsBack()throws Exception{ Voices.setEngine(s,"com.samsung.SMT");
    TextToSpeech t=(TextToSpeech)get(s,"tts"); shadowOf(t).getOnInitListener().onInit(TextToSpeech.ERROR); go(10);
    assertNotSame(t,get(s,"tts")); assertEquals(Voices.GOOGLE,Voices.engine(s)); tts(); assertTrue((Boolean)get(s,"ttsReady")); }
  @Test public void screenLog()throws Exception{
    s.sendBroadcast(new Intent(Intent.ACTION_SCREEN_OFF)); go(10); key(1,900);
    shadowOf(s.getSystemService(PowerManager.class)).setIsInteractive(true); s.sendBroadcast(new Intent(Intent.ACTION_SCREEN_ON)); go(10);
    assertEquals(1,Results.screenOffTimes); assertEquals(1,Results.screenOff[Results.NEXT]);
    assertTrue(Results.join(),Results.join().contains("selama mati: 1")); System.out.println(Results.report());
  }
  void speaking(boolean want)throws Exception{assertEquals(want,get(s,"speaking"));}
  int cur()throws Exception{return (Integer)get(s,"current");}
  void queue()throws Exception{ tts(); shadowOf((TextToSpeech)get(s,"tts")); Field f=TestService.class.getDeclaredField("ttsReady");f.setAccessible(true);
    c.withIntent(new Intent().setAction("read")).startCommand(0,2); }
  @Test public void queueKeys()throws Exception{ tts(); force(0); key(-1,100); String x=shadowOf((TextToSpeech)get(s,"tts")).getSpokenTextList().toString();
    assertFalse(x,x.contains("satu")); assertTrue(x,x.contains("dua")); assertEquals(1,Results.screenOff[Results.SKIP]); assertEquals(7,am.getStreamVolume(3));
    assertTrue(Results.join().contains("lewati notifikasi 1")); }
  java.util.List<CharSequence> said()throws Exception{return new java.util.ArrayList<CharSequence>(shadowOf((TextToSpeech)get(s,"tts")).getSpokenTextList());}
  @Test public void sampleQueuePlays()throws Exception{ queue(); go(100); assertEquals(3,said().size()); speaking(false); assertTrue(((java.util.List)get(s,"queue")).isEmpty()); }
  static final String WA="com.whatsapp";
  android.app.Notification.Builder nb(){ return new android.app.Notification.Builder(s,"uji").setSmallIcon(R.drawable.ic_stat); }
  void post(String pkg,int id,android.app.Notification n){ s.onNotification(new android.service.notification.StatusBarNotification(pkg,pkg,id,null,10,0,0,n,UserHandle.getUserHandleForUid(10),0L)); go(50); }
  android.app.Notification chat(String... m){ android.app.Notification.MessagingStyle st=new android.app.Notification.MessagingStyle("Aku"); for(int i=0;i<m.length;i++){ String[] p=m[i].split(":",2); st.addMessage(p[1],1000L*(i+1),p[0].isEmpty()?null:p[0]); } return nb().setStyle(st).build(); }
  void tws(int type){ AudioDeviceInfo a=org.robolectric.shadows.AudioDeviceInfoBuilder.newBuilder().setType(type).build(); shadowOf(am).setOutputDevices(java.util.Arrays.asList(a)); }
  @Test public void realNotifications()throws Exception{ tts(); tws(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP);
    post(WA,1,chat("Budi:lama","Budi:halo")); assertEquals("[com.whatsapp. Budi. halo]",said().toString());
    post(WA,1,chat("Budi:lama","Budi:halo")); assertEquals(1,said().size());
    post(WA,1,chat("Budi:lama","Budi:halo",":balasanku")); assertEquals(1,said().size());
    post(WA,1,chat("Budi:lama","Budi:halo",":balasanku","Budi:oke","Ani:ikut https://x.id/a")); assertEquals("com.whatsapp. Budi. oke. Ani. ikut tautan",said().get(1).toString());
    post("x.mail",2,nb().setContentTitle("Kantor").setContentText("Rapat pindah").build()); assertEquals("x.mail. Kantor. Rapat pindah",said().get(2).toString());
    post("x.mail",3,nb().setContentTitle("a").setOngoing(true).build()); post("x.mail",4,nb().setContentTitle("a").setGroup("g").setGroupSummary(true).build()); post("x.mail",5,nb().setContentTitle("a").setCategory("transport").build()); assertEquals(3,said().size());
    Reader.toggle(s,"x.mail"); post("x.mail",6,nb().setContentTitle("b").build()); assertEquals(3,said().size());
    tws(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER); post(WA,7,nb().setContentTitle("c").build()); assertEquals(3,said().size());
    String r=Results.report(); for(String w:new String[]{"halo","Budi","Rapat","Kantor"}) assertFalse(r,r.contains(w)); assertTrue(r.contains("TWS tidak tersambung")); }
  void grant(){ android.provider.Settings.Secure.putString(s.getContentResolver(),"enabled_notification_listeners",new android.content.ComponentName(s,Listener.class).flattenToString()); }
  android.media.session.MediaController player(String pkg,int state,String title){ android.media.session.MediaSession ms=new android.media.session.MediaSession(s,pkg); android.media.session.MediaController m=new android.media.session.MediaController(s,ms.getSessionToken()); ShadowMediaController h=shadowOf(m); h.setPackageName(pkg); h.setPlaybackState(new android.media.session.PlaybackState.Builder().setState(state,0,1f).build()); h.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,title).putString(MediaMetadata.METADATA_KEY_ARTIST,"Tulus").build()); shadowOf(s.getSystemService(android.media.session.MediaSessionManager.class)).addController(m); return m; }
  @Test public void music()throws Exception{ assertNull(Music.current(s)); grant(); assertNull(Music.current(s)); player(s.getPackageName(),3,"x"); assertNull(Music.current(s));
    player(Music.YT_MUSIC,2,"Lama"); assertEquals(Music.YT_MUSIC,Music.current(s).getPackageName());
    android.media.session.MediaController sp=player(Music.SPOTIFY,3,"Rahasia"); assertEquals(Music.SPOTIFY,Music.current(s).getPackageName());
    key(1,900); shadowOf(sp).setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,"Baru").build()); go(3000); assertTrue(Results.join(),Results.join().contains("lagu berganti"));
    key(1,900); go(3000); assertTrue(Results.join().contains("TIDAK berganti")); assertFalse(Results.join().contains("Rahasia")); }
  @Test public void twsRecord()throws Exception{ android.bluetooth.BluetoothAdapter a=android.bluetooth.BluetoothAdapter.getDefaultAdapter(); shadowOf(a).setEnabled(false); shadowOf(RuntimeEnvironment.getApplication()).grantPermissions("android.permission.BLUETOOTH_CONNECT","android.permission.BLUETOOTH_SCAN");
    TwsTest t=new TwsTest(s); assertFalse(t.record(0,null)); shadowOf(a).setEnabled(true); final int[] n={0};
    assertTrue(t.record(0,new TwsTest.Done(){public void done(){n[0]++;}})); go(21000); assertEquals(1,n[0]); assertNotNull(TwsTest.results[0]); assertTrue(TwsTest.report().contains("Kanan saja:\n  belum")); 
    t=new TwsTest(s); t.record(1,null); t.stop(); go(21000); assertNull(TwsTest.results[1]); System.out.println(TwsTest.report()); }
  void shot(android.app.Activity a,String f)throws Exception{ go(100); View v=a.getWindow().getDecorView(); Bitmap b=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888); v.draw(new Canvas(b)); try(java.io.FileOutputStream o=new java.io.FileOutputStream("/tmp/robo/"+f+".png")){b.compress(Bitmap.CompressFormat.PNG,100,o);} }
  void install(String pkg,String name){ android.content.pm.PackageInfo pi=new android.content.pm.PackageInfo(); pi.packageName=pkg; pi.applicationInfo=new android.content.pm.ApplicationInfo(); pi.applicationInfo.packageName=pkg; pi.applicationInfo.nonLocalizedLabel=name; ShadowPackageManager pm=shadowOf(s.getPackageManager()); pm.installPackage(pi); pm.setApplicationIcon(pkg,s.getDrawable(R.mipmap.ic_launcher)); android.content.ComponentName cn=new android.content.ComponentName(pkg,"Main"); pm.addActivityIfNotPresent(cn); android.content.IntentFilter f=new android.content.IntentFilter(Intent.ACTION_MAIN); f.addCategory(Intent.CATEGORY_LAUNCHER); try{pm.addIntentFilterForActivity(cn,f);}catch(Exception e){throw new RuntimeException(e);} }
  android.bluetooth.BluetoothDevice bond(String ad,String n){ android.bluetooth.BluetoothAdapter a=android.bluetooth.BluetoothAdapter.getDefaultAdapter(); shadowOf(a).setEnabled(true); android.bluetooth.BluetoothDevice d=a.getRemoteDevice(ad); shadowOf(d).setName(n); shadowOf(a).setBondedDevices(new java.util.HashSet<>(java.util.Arrays.asList(d))); return d; }
  @Test @Config(sdk=34,qualifiers="w384dp-h832dp-xhdpi") public void setupFlow()throws Exception{
    shadowOf(RuntimeEnvironment.getApplication()).grantPermissions("android.permission.BLUETOOTH_CONNECT"); bond("00:11:22:33:44:55","Soundtech S18");
    install("com.whatsapp","WhatsApp"); install("com.instagram.android","Instagram"); install("com.google.android.gm","Gmail"); install("com.discord","Discord");
    ActivityController<MainActivity> mc=Robolectric.buildActivity(MainActivity.class).setup(); assertTrue(mc.get().isFinishing()); assertEquals(SetupActivity.class.getName(),shadowOf(mc.get()).getNextStartedActivity().getComponent().getClassName());
    SetupActivity a=Robolectric.buildActivity(SetupActivity.class).setup().get(); for(int i=0;i<=6;i++){ a.show(i); if(i==5){ ShadowTextToSpeech.addVoice(voice("a","in",false)); ShadowTextToSpeech.addVoice(voice("b","in",false)); shadowOf(ptts(a)).getOnInitListener().onInit(0);} shot(a,"s"+i);} 
    assertEquals("00:11:22:33:44:55",Setup.address(s)); assertTrue(Reader.allowed(s,"com.whatsapp")); assertFalse(Reader.allowed(s,"com.discord"));
    a.dispatchKeyEvent(new KeyEvent(0,24)); go(600); a.dispatchKeyEvent(new KeyEvent(1,24)); a.dispatchKeyEvent(new KeyEvent(0,25)); go(600); a.dispatchKeyEvent(new KeyEvent(1,25)); int v=am.getStreamVolume(3); a.dispatchKeyEvent(new KeyEvent(0,24)); a.dispatchKeyEvent(new KeyEvent(1,24)); assertEquals(v+1,am.getStreamVolume(3));
    Field f=SetupActivity.class.getDeclaredField("drilled"); f.setAccessible(true); assertEquals(7,f.getInt(a)); shot(a,"s6");
    java.lang.reflect.Method m=SetupActivity.class.getDeclaredMethod("finishSetup"); m.setAccessible(true); m.invoke(a); assertTrue(Setup.done(s)); assertFalse(Reader.allowed(s,"x.baru"));
    assertFalse(Robolectric.buildActivity(MainActivity.class).setup().get().isFinishing());
  }
  void bt(String action,android.bluetooth.BluetoothDevice d,int st){ new TwsReceiver().onReceive(RuntimeEnvironment.getApplication(),new Intent(action).putExtra("android.bluetooth.device.extra.DEVICE",d).putExtra("android.bluetooth.profile.extra.STATE",st)); }
  @Test public void autoStart()throws Exception{ android.bluetooth.BluetoothDevice d=bond("00:11:22:33:44:55","S18"); String C="android.bluetooth.device.action.ACL_CONNECTED",D="android.bluetooth.device.action.ACL_DISCONNECTED"; ShadowApplication app=shadowOf(RuntimeEnvironment.getApplication());
    tws(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP); Setup.setDevice(s,"00:11:22:33:44:55","S18"); Setup.finish(s); ShadowService sh=shadowOf(s);
    bt(D,d,0); go(5000); bt(C,d,0); tws(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER); go(30000); assertFalse(sh.isStoppedBySelf());
    bt(D,d,0); go(30000); assertTrue(sh.isStoppedBySelf()); c.destroy(); while(app.getNextStartedService()!=null);
    bt(C,android.bluetooth.BluetoothAdapter.getDefaultAdapter().getRemoteDevice("00:11:22:33:44:66"),0); assertNull(app.getNextStartedService());
    Setup.setAuto(s,false); bt(C,d,0); assertNull(app.getNextStartedService()); Setup.setAuto(s,true);
    bt("android.bluetooth.a2dp.profile.action.CONNECTION_STATE_CHANGED",d,1); assertNull(app.getNextStartedService()); bt("android.bluetooth.a2dp.profile.action.CONNECTION_STATE_CHANGED",d,2); assertEquals(TestService.class.getName(),app.getNextStartedService().getComponent().getClassName()); }
  @Test public void battery()throws Exception{ assertEquals(-1,Battery.level(s)); android.bluetooth.BluetoothDevice d=bond("00:11:22:33:44:55","S18"); Setup.setDevice(s,"00:11:22:33:44:55","S18"); shadowOf(d).setBatteryLevel(80); assertEquals(80,Battery.level(s)); shadowOf(d).setBatteryLevel(-1); assertEquals(-1,Battery.level(s)); shadowOf(d).setBatteryLevel(60); go(16000); assertTrue(Results.join(),Results.join().contains("baterai 60%")); }
  @Test public void nameOnly()throws Exception{ tts(); tws(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP); Setup.setNameOnly(s,true); post(WA,1,chat("Budi:rahasia")); post(WA,1,chat("Budi:rahasia","Budi:lagi","Budi:lagi")); post("x.mail",2,nb().setContentTitle("Kantor").setContentText("isi").build());
    assertEquals("[com.whatsapp. Budi mengirim pesan, com.whatsapp. Budi mengirim pesan, x.mail. Kantor]",said().toString()); }
  @Test public void waitsForCall()throws Exception{ tts(); tws(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP); am.setMode(AudioManager.MODE_IN_CALL); post(WA,1,nb().setContentTitle("c").build()); go(7000); assertEquals(0,said().size()); am.setMode(AudioManager.MODE_NORMAL); go(4000); assertEquals(1,said().size()); }
  @Test public void permission()throws Exception{ assertFalse(Listener.granted(s)); android.provider.Settings.Secure.putString(s.getContentResolver(),"enabled_notification_listeners","a/b:"+new android.content.ComponentName(s,Listener.class).flattenToString()); assertTrue(Listener.granted(s)); }
  void force(int i)throws Exception{ Field f=TestService.class.getDeclaredField("speaking");f.setAccessible(true);f.set(s,true); f=TestService.class.getDeclaredField("current");f.setAccessible(true);f.set(s,i); java.util.List q=(java.util.List)get(s,"queue"); q.clear(); for(String x:new String[]{"satu","dua","tiga"}) q.add(new Reader.Note("App","Budi",x,x)); }
  @Test public void lastAndStop()throws Exception{ tts();
    force(2); key(-1,100); assertEquals(1,Results.screenOff[Results.SKIP]); speaking(false);
    force(0); key(-1,900); assertEquals(1,Results.screenOff[Results.STOP]); speaking(false); assertEquals(0,Results.screenOff[Results.PREV]);
    force(1); key(1,100); assertEquals(1,Results.screenOff[Results.REPEAT]);
    go(100); key(-1,900); assertEquals(1,Results.screenOff[Results.PREV]); assertEquals(7,am.getStreamVolume(3)); }
  void ext(int d){am.setStreamVolume(3,am.getStreamVolume(3)+d,0); s.sendBroadcast(new Intent("android.media.VOLUME_CHANGED_ACTION")); go(150);}
  @Test public void backupPath()throws Exception{
    go(500); ext(1); go(700); assertEquals(8,am.getStreamVolume(3)); assertEquals(1,Results.screenOff[Results.VOL]);
    ext(1); ext(1); go(700); assertEquals(8,am.getStreamVolume(3)); assertEquals(1,Results.screenOff[Results.NEXT]);
    go(500); ext(-1); ext(-1); go(700); assertEquals(8,am.getStreamVolume(3)); assertEquals(1,Results.screenOff[Results.PREV]);
  }

  static Object fld(Object o,String n)throws Exception{ for(Class<?> k=o.getClass();;k=k.getSuperclass()) try{ Field f=k.getDeclaredField(n); f.setAccessible(true); return f.get(o);}catch(NoSuchFieldException e){} }
  TextToSpeech ptts(Object activity)throws Exception{ return (TextToSpeech)fld(fld(activity,"voice"),"tts"); }
  static Bitmap art(int a,int b){ Bitmap m=Bitmap.createBitmap(300,300,Bitmap.Config.ARGB_8888); Paint p=new Paint(); p.setShader(new LinearGradient(0,0,300,300,a,b,Shader.TileMode.CLAMP)); new Canvas(m).drawRect(0,0,300,300,p); p.setShader(null); p.setColor(0xFFFFFFFF); new Canvas(m).drawCircle(150,90,60,p); return m; }
  android.media.session.MediaController song(String pkg,int state,String t,Bitmap b){ android.media.session.MediaController m=player(pkg,state,t); shadowOf(m).setMetadata(meta(t,b)); shadowOf(m).setPlaybackState(new android.media.session.PlaybackState.Builder().setState(state,92000,1f).build()); return m; }
  static MediaMetadata meta(String t,Bitmap b){ MediaMetadata.Builder x=new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,t).putString(MediaMetadata.METADATA_KEY_ARTIST,"Tulus").putLong(MediaMetadata.METADATA_KEY_DURATION,243000); if(b!=null) x.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART,b); return x.build(); }
  void work(){ for(int i=0;i<6;i++){ try{Thread.sleep(60);}catch(InterruptedException e){} go(150);} }
  void sessions(android.media.session.MediaController... m){ shadowOf(s.getSystemService(android.media.session.MediaSessionManager.class)).clearControllers(); for(android.media.session.MediaController x:m) shadowOf(s.getSystemService(android.media.session.MediaSessionManager.class)).addController(x); }
  void drag(View v,float from,float to,float y,int steps,long gap){ long t0=SystemClock.uptimeMillis(); float w=v.getWidth(); for(int i=0;i<=steps+1;i++){ int act=i==0?0:i>steps?1:2; float x=(from+(to-from)*Math.min(i,steps)/steps)*w; MotionEvent e=MotionEvent.obtain(t0,SystemClock.uptimeMillis(),act,x,y,0); v.dispatchTouchEvent(e); e.recycle(); if(i<steps) go(gap);} }
  Pager pager(Object a)throws Exception{ return (Pager)fld(a,"pager"); }
  static final String HOME="w384dp-h800dp-xhdpi";

  @Test @Config(sdk=34,qualifiers=HOME) public void home()throws Exception{ tts(); grant(); Setup.finish(s); Reader.offer(s,WA,true); install(WA,"WhatsApp"); install(Music.SPOTIFY,"Spotify"); install(Music.YT_MUSIC,"YT Music");
    android.bluetooth.BluetoothDevice d=bond("00:11:22:33:44:55","S18"); Setup.setDevice(s,"00:11:22:33:44:55","S18"); shadowOf(d).setBatteryLevel(80); tws(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP);
    android.media.session.MediaController yt=song(Music.YT_MUSIC,3,"Hati-Hati di Jalan",art(0xFF203A70,0xFFE08040));
    MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get(); work(); shot(a,"h-dark"); assertEquals(0,pager(a).page());
    PlayerPage pg=((PlayerPage[])fld(a,"players"))[0]; assertEquals(1f,((Cover)fld(pg,"cover")).covered(),0); assertEquals("1.3",((android.widget.TextView)fld(pg,"now")).getText().toString().substring(0,3)); assertEquals("4.03",((android.widget.TextView)fld(pg,"end")).getText().toString());
    // swipe: follows the finger, a flick moves one page, a short slow swipe returns
    Pager pr=pager(a); float w=pr.getWidth(); drag(pr,.5f,.35f,300,10,40); go(600); assertEquals(0,pr.page()); assertEquals(0,pr.getScrollX());
    ShadowChoreographer.setPaused(true); ShadowChoreographer.setFrameDelay(Duration.ofMillis(16)); drag(pr,.8f,.55f,300,5,10); System.out.println("PASSinfo x="+pr.getScrollX()+" page="+pr.page()+" w="+w); assertTrue(pr.getScrollX()>0&&pr.getScrollX()<w); StringBuilder path=new StringBuilder(); int lastX=pr.getScrollX(); for(int k=0;k<6;k++){ go(16); path.append(pr.getScrollX()).append(" "); assertTrue(pr.getScrollX()>=lastX); lastX=pr.getScrollX(); } System.out.println("PASSinfo jalur "+path); assertTrue(lastX<w); shot(a,"h-moving"); for(int k=0;k<30;k++) go(16); ShadowChoreographer.setPaused(false); assertEquals(1,pr.page()); assertEquals((int)w,pr.getScrollX()); shot(a,"h-closed");
    drag(pr,.9f,.1f,300,10,10); go(600); assertEquals(2,pr.page()); drag(pr,.9f,.1f,300,10,10); go(600); assertEquals(2,pr.page()); assertEquals((int)(2*w),pr.getScrollX()); shot(a,"h-chat-empty");
    a.setDark(false); go(500); assertFalse(Palette.get(a).dark); pr=pager(a); assertEquals(2,pr.page()); pr.show(0); go(400); work(); shot(a,"h-light"); drag(pr,.9f,.9f,300,1,10); pr.scrollTo((int)(w*1.6f),0); shot(a,"h-half"); pr.scrollTo((int)(w*.5f),0); shot(a,"h-half0"); pr.scrollTo(0,0); assertEquals(0,pr.getScrollX());
    // no cover, no battery
    sessions(song(Music.YT_MUSIC,2,"Judul lagu yang sangat panjang sekali sampai tidak muat",null)); shadowOf(d).setBatteryLevel(-1); a.setDark(true); go(100); work(); assertEquals(92/243f,(Float)fld(fld(((PlayerPage[])fld(a,"players"))[0],"bar"),"at"),.01f); shot(a,"h-noart");
    tws(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER); go(11000); shot(a,"h-notws"); }

  @Test @Config(sdk=34,qualifiers=HOME) public void chatPage()throws Exception{ grant(); Setup.finish(s); tws(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP); Reader.offer(s,WA,true); Reader.offer(s,"x.mail",true); install(WA,"WhatsApp"); install("x.mail","Telegram");
    MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get(); go(100);
    post(WA,1,chat("Rumah:Tolong mampir beli telur dan roti")); post("x.mail",2,nb().setContentTitle("Kantor").setContentText("Rapat besok pagi pindah ke jam sepuluh").build()); post(WA,3,chat("Budi:Nanti sore jadi ketemu jam lima di tempat biasa ya."));
    assertEquals(3,s.chats().size()); assertEquals("Budi",s.chats().get(0).from); assertEquals(0,pager(a).page());
    ((java.util.List)get(s,"queue")).clear(); pager(a).show(2); go(400); shot(a,"h-chat");
    force(0); ((java.util.List)get(s,"queue")).set(0,s.chats().get(0)); TestService.onChange.run(); go(400); assertNotNull(s.reading()); shot(a,"h-reading");
    Field f=TestService.class.getDeclaredField("speaking"); f.setAccessible(true); f.set(s,false); ((java.util.List)get(s,"queue")).clear(); TestService.onChange.run(); go(400); assertNull(s.reading()); shot(a,"h-chat2");
    a.setDark(false); go(400); shot(a,"h-chat-light");
    tts(); go(5000); s.readAll(); go(100); String x=said().toString(); assertTrue(x,x.indexOf("Tolong")<x.indexOf("Rapat")&&x.indexOf("Rapat")<x.indexOf("Nanti")); assertTrue(s.chats().size()==3);
    assertFalse(Results.report().contains("Rapat")); }

  @Test public void groupNote()throws Exception{ Reader rd=new Reader(); android.app.Notification.MessagingStyle st=new android.app.Notification.MessagingStyle("Aku").setConversationTitle("Futsal"); st.addMessage("lama",1000L,"Budi"); Reader.Note n=rd.read(s,sbn(st)); assertEquals("Futsal",n.from); assertEquals("Budi: lama",n.text); assertTrue(n.spoken.contains("Grup Futsal. Budi. lama"));
    st.addMessage("satu",2000L,"Budi"); st.addMessage("dua",3000L,"Budi"); st.addMessage("tiga",4000L,"Ani"); assertEquals("Budi: satu\ndua\nAni: tiga",rd.read(s,sbn(st)).text); assertNull(rd.read(s,sbn(st))); }
  android.service.notification.StatusBarNotification sbn(android.app.Notification.MessagingStyle st){ return new android.service.notification.StatusBarNotification(WA,WA,9,null,10,0,0,nb().setStyle(st).build(),UserHandle.getUserHandleForUid(10),0L); }

  @Test @Config(sdk=34,qualifiers=HOME) public void driveSwitch()throws Exception{ grant(); Setup.finish(s); MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get(); go(100); Toggle t=(Toggle)fld(a,"drive"); assertTrue(t.isOn());
    ShadowApplication app=shadowOf(RuntimeEnvironment.getApplication()); while(app.getNextStartedService()!=null); t.performClick(); assertEquals("stop",app.getNextStartedService().getAction()); c.destroy(); go(200); assertFalse(t.isOn()); shot(a,"h-off");
    t.performClick(); go(10); assertNull(app.getNextStartedService()); a.onRequestPermissionsResult(1,new String[0],new int[0]); assertEquals(TestService.class.getName(),app.getNextStartedService().getComponent().getClassName()); }

  @Test @Config(sdk=34,qualifiers=HOME) public void spotifyFirst()throws Exception{ grant(); Setup.finish(s); song(Music.YT_MUSIC,2,"A",null); song(Music.SPOTIFY,3,"B",null); ActivityController<MainActivity> x=Robolectric.buildActivity(MainActivity.class).setup(); go(500); assertEquals(1,pager(x.get()).page()); x.pause(); pager(x.get()).show(0); x.resume(); go(500); assertEquals(0,pager(x.get()).page()); }

  @Test @Config(sdk=34,qualifiers="w384dp-h1500dp-xhdpi") public void otherScreens()throws Exception{ key(1,900); install(WA,"WhatsApp"); install("com.discord","Discord"); install("com.google.android.gm","Gmail"); install("com.instagram.android","Instagram"); Setup.finish(s);
    ShadowTextToSpeech.addVoice(voice("a","in",false)); ShadowTextToSpeech.addVoice(voice("b","in",false));
    SettingsActivity a=Robolectric.buildActivity(SettingsActivity.class).setup().get(); shadowOf(ptts(a)).getOnInitListener().onInit(0); go(50); Voices.nextVoice(s,Voices.indonesian(ptts(a))); shot(a,"settings");
    AppsActivity b=Robolectric.buildActivity(AppsActivity.class).setup().get(); shot(b,"apps"); Palette.setDark(s,false); shot(Robolectric.buildActivity(TestActivity.class).setup().get(),"test"); shot(Robolectric.buildActivity(SettingsActivity.class).setup().get(),"settings-light"); }

  @Test @Config(sdk=34,qualifiers="w360dp-h560dp-xhdpi") public void smallScreen()throws Exception{ RuntimeEnvironment.setFontScale(1.6f); grant(); Setup.finish(s); song(Music.YT_MUSIC,3,"Hati-Hati",art(0xFF205030,0xFFF0F0F0)); MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get(); work(); shot(a,"h-small"); assertTrue(pager(a).getHeight()>=600); }

  static final String MORPHE="app.morphe.android.apps.youtube.music";
  String opens(String card){ Intent i=Music.launcher(s,card); return i==null?null:i.getComponent().getPackageName(); }
  @Test @Config(sdk=34,qualifiers=HOME) public void ytVariants()throws Exception{ grant(); Setup.finish(s); install("x.other","Kalender"); assertNull(opens(Music.YT_MUSIC));
    install(Music.YT_MUSIC,"YouTube Music"); assertEquals(Music.YT_MUSIC,opens(Music.YT_MUSIC)); install(MORPHE,"YT Music Morphe"); assertEquals(MORPHE,opens(Music.YT_MUSIC));
    install("x.bebas","YouTube Music X"); assertTrue(Music.same(s,Music.YT_MUSIC,"x.bebas")); assertFalse(Music.same(s,Music.YT_MUSIC,"com.google.android.youtube")); assertFalse(Music.same(s,Music.YT_MUSIC,Music.SPOTIFY)); assertFalse(Music.same(s,Music.SPOTIFY,MORPHE));
    android.media.session.MediaController of=song(Music.YT_MUSIC,2,"Lama",null); MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get(); go(100); PlayerPage p0=((PlayerPage[])fld(a,"players"))[0]; assertEquals("Lama",((android.widget.TextView)fld(p0,"title")).getText().toString());
    sessions(of,song(MORPHE,3,"Dari Morphe",art(0xFF402060,0xFF60A0C0))); go(2500); work(); assertEquals("Dari Morphe",((android.widget.TextView)fld(p0,"title")).getText().toString()); assertTrue(p0.playing()); assertEquals(0,pager(a).page()); assertEquals(MORPHE,opens(Music.YT_MUSIC)); shot(a,"h-morphe");
    sessions(); go(2500); assertEquals(android.view.View.GONE,((View)fld(p0,"player")).getVisibility()); }

  @Test public void twsServices()throws Exception{ android.bluetooth.BluetoothDevice d=bond("00:11:22:33:44:55","S18"); shadowOf(d).setUuids(new ParcelUuid[]{ParcelUuid.fromString("0000110b-0000-1000-8000-00805f9b34fb"),ParcelUuid.fromString("df21fe2c-2515-4fdb-8886-f12c4d67927c")});
    TwsTest t=new TwsTest(s); java.lang.reflect.Method m=TwsTest.class.getDeclaredMethod("services",android.bluetooth.BluetoothDevice.class); m.setAccessible(true); m.invoke(t,d); Field f=TwsTest.class.getDeclaredField("events"); f.setAccessible(true); assertEquals("[layanan 110b, layanan df21fe2c-2515-4fdb-8886-f12c4d67927c]",f.get(t).toString()); }

  @Test public void twsSerial()throws Exception{ android.bluetooth.BluetoothDevice d=bond("00:11:22:33:44:55","S18");
    TwsTest.Serial x=new TwsTest.Serial(d); x.start(); Field f=TwsTest.Serial.class.getDeclaredField("socket"); f.setAccessible(true); for(int i=0;i<100&&!x.heard().startsWith("tersambung");i++) Thread.sleep(20); assertEquals("tersambung, tidak ada data",x.heard());
    shadowOf((android.bluetooth.BluetoothSocket)f.get(x)).getInputStreamFeeder().write(new byte[]{(byte)0xaa,1,2}); shadowOf((android.bluetooth.BluetoothSocket)f.get(x)).getInputStreamFeeder().flush(); for(int i=0;i<100&&!x.heard().contains("data aa");i++) Thread.sleep(20); assertEquals("tersambung, data aa0102",x.heard());
    x.close(); }

  @Test public void batteryJump()throws Exception{ android.bluetooth.BluetoothDevice d=bond("00:11:22:33:44:55","S18"); Setup.setDevice(s,"00:11:22:33:44:55","S18"); tws(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP); shadowOf(d).setBatteryLevel(80); go(6000); assertFalse(Results.join().contains("jadi"));
    shadowOf(d).setBatteryLevel(-1); go(6000); shadowOf(d).setBatteryLevel(80); go(6000); assertFalse(Results.join().contains("jadi")); shadowOf(d).setBatteryLevel(60); go(11000); assertEquals(2,Results.join().split("80% jadi 60%",-1).length); }

  static final BudWatch.Event N_=BudWatch.Event.NONE,J_=BudWatch.Event.JOINED,L_=BudWatch.Event.LEFT;
  @Test public void budWatch(){ long M=60000; BudWatch b=new BudWatch(); assertEquals(N_,b.update(0,true,100)); assertEquals(N_,b.update(10000,true,80)); assertEquals(N_,b.update(21000,true,80));
    // S18 test: left 80%, both 70%; then the right one turns off again
    assertEquals(J_,b.update(2*M,true,70)); assertTrue(b.joined(2*M)); assertEquals(N_,b.update(3*M,true,70)); assertEquals(L_,b.update(4*M,true,80)); assertFalse(b.joined(4*M));
    // a normal drop every 45 minutes: silent
    assertEquals(N_,b.update(49*M,true,70)); assertEquals(N_,b.update(94*M,true,60)); assertEquals(J_,b.update(95*M,true,50)); assertEquals(N_,b.update(96*M,true,40)); assertEquals(L_,b.update(97*M,true,60));
    assertEquals(J_,b.update(140*M,true,40)); assertEquals(N_,b.update(141*M,true,30)); assertFalse(b.joined(151*M)); assertEquals(J_,b.update(200*M,true,90)); assertEquals(N_,b.update(200*M+1,true,-1)); assertEquals(N_,b.update(201*M,false,-1)); assertFalse(b.joined(201*M)); }
  @Test @Config(sdk=34,qualifiers=HOME) public void budWarning()throws Exception{ android.bluetooth.BluetoothDevice d=bond("00:11:22:33:44:55","S18"); Setup.setDevice(s,"00:11:22:33:44:55","S18"); Setup.finish(s); grant(); tts(); tws(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP); shadowOf(d).setBatteryLevel(80); MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get(); go(45000); assertEquals(0,said().size());
    shadowOf(d).setBatteryLevel(70); go(6000); assertEquals(1,said().size()); assertTrue(said().get(0).toString().startsWith("Cek earbud satunya")); assertTrue(s.otherBudOn()); assertEquals(0,s.chats().size()); go(1000); shot(a,"h-bud"); go(20000); assertEquals(1,said().size());
    shadowOf(d).setBatteryLevel(80); go(11000); assertFalse(s.otherBudOn()); assertEquals(1,said().size()); Setup.setWarnBud(s,false); shadowOf(d).setBatteryLevel(50); go(11000); assertEquals(1,said().size()); }

  String txt(Object p,String f)throws Exception{ return ((android.widget.TextView)fld(p,f)).getText().toString(); }
  void change(android.media.session.MediaController m,String t,Bitmap b){ MediaMetadata x=meta(t,b); shadowOf(m).setMetadata(x); for(android.media.session.MediaController.Callback k:shadowOf(m).getCallbacks()) k.onMetadataChanged(x); }
  /** draw the card right now, without advancing the clock */
  void snap(android.app.Activity a,String f)throws Exception{ View v=a.getWindow().getDecorView(); Bitmap b=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888); v.draw(new Canvas(b)); try(java.io.FileOutputStream o=new java.io.FileOutputStream("/tmp/robo/"+f+".png")){b.compress(Bitmap.CompressFormat.PNG,100,o);} }
  void frames(int n){ for(int i=0;i<n;i++) go(16); }
  /** wait for the image to be ready on another thread without advancing the clock */
  void bake()throws Exception{ ((java.util.concurrent.ExecutorService)fld2(Cover.class,"WORK")).submit(new Runnable(){public void run(){}}).get(); go(16); }
  static Object fld2(Class<?> c,String n)throws Exception{ Field f=c.getDeclaredField(n); f.setAccessible(true); return f.get(null); }
  static Bitmap photo(String n){ return android.graphics.BitmapFactory.decodeFile(System.getProperty("images")+"/"+n); }
  @Test @Config(sdk=34,qualifiers=HOME) public void liquid()throws Exception{ grant(); Setup.finish(s); android.media.session.MediaController m=song(Music.YT_MUSIC,3,"Jalan Pulang",photo("rocket-sq.jpg")); MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get(); work(); PlayerPage p=((PlayerPage[])fld(a,"players"))[0]; Cover cv=(Cover)fld(p,"cover"); assertFalse(cv.flooding());
    ShadowChoreographer.setPaused(true); ShadowChoreographer.setFrameDelay(Duration.ofMillis(16));
    ((View)fld(p,"next")).performClick(); frames(13); assertEquals(1f,(Float)fld(cv,"lean"),.01f); assertEquals(.65f,((View)fld(p,"title")).getAlpha(),.01f); shot(a,"q0");
    change(m,"Kopi Pagi",photo("coffee-c.jpg")); bake(); assertTrue(cv.flooding()); for(int k=1;k<=9;k++){ frames(5); snap(a,"q"+k); } assertEquals("Kopi Pagi",txt(p,"title")); frames(14); assertFalse(cv.flooding()); assertNull(fld(cv,"old")); assertEquals(1f,((View)fld(p,"title")).getAlpha(),0); assertEquals(0f,((View)fld(p,"title")).getTranslationX(),0); 
    // the same song sends a sharper image: does not flow twice
    frames(200); change(m,"Kopi Pagi",art(1,2)); bake(); assertFalse(cv.flooding()); frames(30);
    // backwards, then pressed again midway: the last one wins
    ((View)fld(p,"prev")).performClick(); frames(5); change(m,"Satu",photo("rocket-sq.jpg")); bake(); assertEquals(-1,((Integer)fld(cv,"dir")).intValue()); for(int k=1;k<=4;k++){ frames(5); snap(a,"r"+k); } ((View)fld(p,"prev")).performClick(); change(m,"Dua",photo("coffee-c.jpg")); bake(); change(m,"Tiga",photo("hubble_deep_field-c.jpg")); bake(); frames(120); assertFalse(cv.flooding()); assertNull(fld(cv,"waiting")); assertEquals("Tiga",txt(p,"title")); assertEquals("Tulus",txt(p,"artist")); 
    // title first, cover later
    change(m,"Empat",null); frames(12); assertFalse(cv.flooding()); change(m,"Empat",photo("rocket-sq.jpg")); bake(); assertTrue(cv.flooding()); assertEquals(-1,((Integer)fld(cv,"dir")).intValue()); frames(70); assertEquals(1f,cv.covered(),0);
    // a press with no result: return
    ((View)fld(p,"next")).performClick(); frames(20); assertEquals(1f,(Float)fld(cv,"lean"),.01f); frames(90); assertEquals(0f,(Float)fld(cv,"lean"),0); assertEquals(1f,((View)fld(p,"title")).getAlpha(),0);
    // the song ends by itself: counts as forward; losing the cover mid-flow breaks nothing
    frames(300); change(m,"Lima",photo("coffee-c.jpg")); bake(); assertEquals(1,((Integer)fld(cv,"dir")).intValue()); frames(10); change(m,"Enam",null); frames(120); assertEquals(0f,cv.covered(),0); assertEquals("Enam",txt(p,"title")); a.setDark(false); frames(30); ShadowChoreographer.setPaused(false); }
  @Test @Config(sdk=34,qualifiers=HOME) public void parallax()throws Exception{ grant(); Setup.finish(s); install(Music.SPOTIFY,"Spotify"); song(Music.YT_MUSIC,3,"Jalan Pulang",photo("rocket-sq.jpg")); song(Music.SPOTIFY,2,"Kopi Pagi",photo("coffee-c.jpg")); MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get(); work(); Pager pr=pager(a); int w=pr.getWidth(); PlayerPage p=((PlayerPage[])fld(a,"players"))[0];
    pr.scrollTo(w*3/10,0); assertEquals(.12f*w,((View)fld(p,"cover")).getTranslationX(),2); assertEquals(.55f,((View)fld(p,"player")).getAlpha(),.01f); shot(a,"p3"); pr.scrollTo(w*6/10,0); shot(a,"p6"); pr.scrollTo(w*15/10,0); shot(a,"p15");
    pr.show(1); go(700); assertEquals(w,pr.getScrollX()); View b=(View)fld(((PlayerPage[])fld(a,"players"))[1],"player"); assertEquals(1f,b.getAlpha(),0); assertEquals(0f,b.getTranslationX(),0); assertEquals(View.LAYER_TYPE_NONE,b.getLayerType()); a.setDark(false); go(500); b=(View)fld(((PlayerPage[])fld(a,"players"))[1],"player"); assertEquals(1f,b.getAlpha(),0); }

  @Test @Config(sdk=34,qualifiers=HOME) public void missedStart()throws Exception{ android.bluetooth.BluetoothDevice d=bond("00:11:22:33:44:55","S18"); Setup.setDevice(s,"00:11:22:33:44:55","S18"); Setup.finish(s); grant(); ShadowApplication app=shadowOf(RuntimeEnvironment.getApplication()); Context x=RuntimeEnvironment.getApplication(); c.destroy(); go(100); assertFalse(TestService.running); Setup.setPaused(x,false); while(app.getNextStartedService()!=null);
    Intent up=new Intent(Intent.ACTION_MY_PACKAGE_REPLACED); new TwsReceiver().onReceive(x,up); assertNull(app.getNextStartedService()); tws(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP); shadowOf(d).setBatteryLevel(60);
    new TwsReceiver().onReceive(x,up); assertEquals(TestService.class.getName(),app.getNextStartedService().getComponent().getClassName());
    ActivityController<MainActivity> a=Robolectric.buildActivity(MainActivity.class).setup(); assertNotNull(app.getNextStartedService()); go(25000); assertNull(app.getNextStartedService()); a.pause();
    Setup.setPaused(x,true); a.resume(); assertNull(app.getNextStartedService()); a.pause(); bt("android.bluetooth.device.action.ACL_DISCONNECTED",d,0); assertFalse(Setup.paused(x)); Setup.setAuto(x,false); a.resume(); assertNull(app.getNextStartedService()); }

  @Test public void budSwap(){ long M=60000; BudWatch b=new BudWatch(); b.update(0,true,50); b.update(M,true,50); b.update(2*M,false,-1); assertEquals(N_,b.update(3*M,true,90)); assertEquals(N_,b.update(4*M,true,90)); assertEquals(J_,b.update(5*M,true,80));
    b=new BudWatch(); b.update(0,true,20); b.update(M,true,20); assertEquals(N_,b.update(2*M,true,90)); assertEquals(J_,b.update(3*M,true,60)); }
  @Test public void budSwapQuick()throws Exception{ android.bluetooth.BluetoothDevice d=bond("00:11:22:33:44:55","S18"); Setup.setDevice(s,"00:11:22:33:44:55","S18"); Setup.finish(s); tts(); tws(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP); shadowOf(d).setBatteryLevel(50); go(45000); s.onTws(false); go(1000); s.onTws(true); shadowOf(d).setBatteryLevel(90); go(60000); assertEquals(0,said().size()); assertFalse(s.otherBudOn()); }

  void twice(int d){ key(d,80); go(80); key(d,80); go(400); }
  int n(int k){ return Results.screenOff[k]; }
  @Test public void doubleKeys()throws Exception{ s.getSharedPreferences("keys",0).edit().clear().commit(); assertEquals(Keys.DOUBLE,Keys.skip(s));
    key(1,100); assertEquals(7,am.getStreamVolume(3)); go(400); assertEquals(8,am.getStreamVolume(3)); twice(1); assertEquals(1,n(Results.NEXT)); assertEquals(8,am.getStreamVolume(3)); twice(-1); assertEquals(1,n(Results.PREV)); assertEquals(8,am.getStreamVolume(3)); assertEquals(0,Results.viaBackup);
    // hold: the volume keeps moving, going up at most 5 steps
    am.setStreamVolume(3,5,0); go(700); key(1,3000); assertEquals(10,am.getStreamVolume(3)); go(1000); key(-1,1000); int v=am.getStreamVolume(3); assertTrue(""+v,v<=7&&v>=6); go(2000); assertEquals(v,am.getStreamVolume(3)); assertEquals(1,n(Results.NEXT)); assertEquals(1,n(Results.PREV)); }
  @Test public void messageKeys()throws Exception{ tts(); Keys.setSkip(s,Keys.DOUBLE); force(1); key(-1,60); assertEquals(1,n(Results.SKIP)); // default: messages respond at once
    Keys.setMessage(s,Keys.HOLD); assertEquals(Keys.DOUBLE,Keys.stop(s)); force(0); key(-1,900); assertEquals(2,n(Results.SKIP)); force(0); twice(-1); assertEquals(1,n(Results.STOP)); speaking(false);
    Keys.setStop(s,Keys.HOLD); assertEquals(Keys.TAP,Keys.message(s)); Keys.setMessage(s,Keys.DOUBLE); assertEquals(Keys.HOLD,Keys.stop(s)); force(0); twice(1); assertEquals(1,n(Results.REPEAT)); int v=am.getStreamVolume(3); force(0); key(1,80); go(400); assertEquals(v+1,am.getStreamVolume(3)); force(0); key(-1,900); assertEquals(2,n(Results.STOP)); speaking(false); assertEquals(0,n(Results.NEXT)+n(Results.PREV));
    for(int m=0;m<3;m++) for(int k=1;k<3;k++){ Keys.setMessage(s,m); Keys.setStop(s,k); assertTrue(Keys.message(s)!=Keys.stop(s)); assertEquals(k,Keys.stop(s)); Keys.setStop(s,k); Keys.setMessage(s,m); assertTrue(Keys.message(s)!=Keys.stop(s)); assertEquals(m,Keys.message(s)); } }
  @Test @Config(sdk=34,qualifiers=HOME) public void caseCard()throws Exception{ android.bluetooth.BluetoothDevice d=bond("00:11:22:33:44:55","S18"); Setup.setDevice(s,"00:11:22:33:44:55","S18"); Setup.finish(s); grant(); tts(); shot(Robolectric.buildActivity(MainActivity.class).setup().get(),"b0"); tws(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP); shot(Robolectric.buildActivity(MainActivity.class).setup().get(),"b1"); shadowOf(d).setBatteryLevel(80); MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get(); go(45000); shot(a,"b2"); shadowOf(d).setBatteryLevel(60); go(6700); shot(a,"b3"); a.setDark(false); go(1200); shot(a,"b4"); }
  @Test @Config(sdk=34,qualifiers="w384dp-h1900dp-xhdpi") public void keysPanel()throws Exception{ Setup.finish(s); SettingsActivity a=Robolectric.buildActivity(SettingsActivity.class).setup().get(); Keys.setSkip(s,Keys.DOUBLE); a=Robolectric.buildActivity(SettingsActivity.class).setup().get(); shot(a,"k0"); KeysPanel k=null; java.util.ArrayDeque<View> q=new java.util.ArrayDeque<>(); q.add(a.getWindow().getDecorView()); while(!q.isEmpty()){ View v=q.poll(); if(v instanceof KeysPanel) k=(KeysPanel)v; if(v instanceof android.view.ViewGroup) for(int i=0;i<((android.view.ViewGroup)v).getChildCount();i++) q.add(((android.view.ViewGroup)v).getChildAt(i)); }
    ((android.widget.TextView[])fld2(Segments.class,"names",fld(k,"message")))[2].performClick(); go(400); assertEquals(Keys.DOUBLE,Keys.stop(s)); assertEquals(0,fld2(Segments.class,"chosen",fld(k,"stop"))); shot(a,"k1"); }
  static Object fld2(Class<?> c,String n,Object o)throws Exception{ Field f=c.getDeclaredField(n); f.setAccessible(true); return f.get(o); }
  @Test @Config(sdk=34,qualifiers="w384dp-h832dp-xhdpi") public void practiceDouble()throws Exception{ Keys.setSkip(s,Keys.DOUBLE); SetupActivity a=Robolectric.buildActivity(SetupActivity.class).setup().get(); a.show(6); int v=am.getStreamVolume(3); for(int d:new int[]{24,25}) { for(int i=0;i<2;i++){ a.dispatchKeyEvent(new KeyEvent(0,d)); go(60); a.dispatchKeyEvent(new KeyEvent(1,d)); go(60);} go(400);} assertEquals(3,fld(a,"drilled")); assertEquals(v,am.getStreamVolume(3)); a.dispatchKeyEvent(new KeyEvent(0,24)); go(60); a.dispatchKeyEvent(new KeyEvent(1,24)); go(400); assertEquals(v+1,am.getStreamVolume(3)); assertEquals(7,fld(a,"drilled")); shot(a,"s6d"); }
}
