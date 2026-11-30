package com.flipmusic.player;
import android.content.*; import android.media.*; import android.media.session.*; import android.os.*; import android.graphics.Bitmap; import java.util.*;
final class Sessions {
 static final String[] PACKAGES={"com.flipmusic.player","com.spotify.music","com.google.android.apps.youtube.music","ru.yandex.music"};
 static final String[] NAMES={"Свои файлы","Spotify","YouTube Music","Яндекс Музыка"};
 static int selected(Context c){return c.getSharedPreferences("settings",0).getInt("source",0);}
 static android.content.SharedPreferences prefs(Context c){return c.getSharedPreferences("settings",0);}
 static void select(Context c,int i){if(i<0||i>=NAMES.length)return;int old=selected(c);if(old==i)return;MediaController previous=controller(c);if(previous!=null){remember(c,previous,old);pause(previous);}prefs(c).edit().putInt("source",i).remove("pendingSource").remove("pendingUntil").apply();CoverWidget.refresh(c);}
 static void clearPending(Context c){prefs(c).edit().remove("pendingSource").remove("pendingUntil").remove("pendingPlay").remove("pendingPrepared").remove("pendingFirstSeen").remove("pendingLastPause").remove("pendingTrack").remove("pendingPackage").apply();}
 static boolean moving(MediaController m){if(m==null||m.getPlaybackState()==null)return false;int v=m.getPlaybackState().getState();return v==PlaybackState.STATE_PLAYING||v==PlaybackState.STATE_BUFFERING||v==PlaybackState.STATE_CONNECTING||v==PlaybackState.STATE_FAST_FORWARDING||v==PlaybackState.STATE_REWINDING;}
 static void pause(MediaController m){if(moving(m))m.getTransportControls().pause();}
 static MediaController switchTo(Context c,int i){if(i!=selected(c))select(c,i);clearPending(c);MediaController m=controller(c);if(m!=null){pause(m);CoverWidget.refresh(c);}else{queuePending(c,i,false);}return m;}
 static void queuePending(Context c,int i,boolean play){clearPending(c);prefs(c).edit().putInt("pendingSource",i).putLong("pendingUntil",SystemClock.elapsedRealtime()+30000).putBoolean("pendingPlay",play).putString("pendingTrack",last(c,i,"id")).putString("pendingPackage",last(c,i,"package")).apply();}
 static void requestPlay(Context c,int i){clearPending(c);MediaController m=controller(c);if(m!=null)resume(c,m,i);else queuePending(c,i,true);}

 static void remember(Context c,MediaController m,int i){if(m==null||m.getMetadata()==null)return;String title=meta(m,MediaMetadata.METADATA_KEY_TITLE,"");if(title.isEmpty())return;String key="last."+i+".";android.content.SharedPreferences.Editor e=prefs(c).edit().putString(key+"title",title).putString(key+"artist",meta(m,MediaMetadata.METADATA_KEY_ARTIST,"")).putString(key+"id",meta(m,MediaMetadata.METADATA_KEY_MEDIA_ID,"")).putString(key+"package",m.getPackageName());e.apply();}
 static String last(Context c,int i,String field){return prefs(c).getString("last."+i+"."+field,"");}
 static void resume(Context c,MediaController m,int i){if(m==null||playing(m))return;String saved=last(c,i,"id");String actual=meta(m,MediaMetadata.METADATA_KEY_MEDIA_ID,"");PlaybackState s=m.getPlaybackState();if(!saved.isEmpty()&&!saved.equals(actual)&&last(c,i,"package").equals(m.getPackageName())&&s!=null&&(s.getActions()&PlaybackState.ACTION_PLAY_FROM_MEDIA_ID)!=0){m.getTransportControls().playFromMediaId(saved,null);}else m.getTransportControls().play();}
 static void pending(Context c){android.content.SharedPreferences p=prefs(c);int i=p.getInt("pendingSource",-1);if(i<0)return;long now=SystemClock.elapsedRealtime();if(i!=selected(c)||now>p.getLong("pendingUntil",0)){clearPending(c);return;}MediaController m=controller(c);if(m==null)return;PlaybackState state=m.getPlaybackState();if(state==null)return;
  if(p.getBoolean("pendingPlay",false)){clearPending(c);resume(c,m,i);return;}
  long first=p.getLong("pendingFirstSeen",0);if(first==0){first=now;p.edit().putLong("pendingFirstSeen",first).apply();}
  if(moving(m)){if(now-p.getLong("pendingLastPause",0)>500){p.edit().putLong("pendingLastPause",now).apply();pause(m);}return;}
  if(!p.getBoolean("pendingPrepared",false)){String id=p.getString("pendingTrack","");String pkg=p.getString("pendingPackage","");String actual=meta(m,MediaMetadata.METADATA_KEY_MEDIA_ID,"");p.edit().putBoolean("pendingPrepared",true).apply();if(!id.isEmpty()&&!id.equals(actual)&&pkg.equals(m.getPackageName())&&(state.getActions()&PlaybackState.ACTION_PREPARE_FROM_MEDIA_ID)!=0){m.getTransportControls().prepareFromMediaId(id,null);return;}}
  if(now-first>5000)clearPending(c);
 }
 static void rememberAll(Context c){for(MediaController m:all(c)){for(int i=1;i<PACKAGES.length;i++)if(PACKAGES[i].equals(m.getPackageName()))remember(c,m,i);if(localCandidate(m)&&playing(m))remember(c,m,0);}}
 static Intent sourceIntent(Context c,int i){String pkg=i==0?prefs(c).getString("localPlayerPackage",""):PACKAGES[i];if(pkg.isEmpty())return null;return c.getPackageManager().getLaunchIntentForPackage(pkg);}
 static boolean launchSource(Context c,int i){Intent intent=sourceIntent(c,i);if(intent==null)return false;try{intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);c.startActivity(intent);return true;}catch(Exception e){return false;}}
 static String stamp(long ms){long s=Math.max(0,ms)/1000;return String.format(java.util.Locale.ROOT,"%d:%02d",s/60,s%60);}
 static final Map<MediaSession.Token,android.support.v4.media.session.MediaControllerCompat> compatControllers=new HashMap<>();
 static final Map<MediaSession.Token,android.support.v4.media.session.MediaControllerCompat.Callback> compatCallbacks=new HashMap<>();
 static android.support.v4.media.session.MediaControllerCompat compat(Context c,MediaController m){if(m==null)return null;try{Context app=c.getApplicationContext();MediaSession.Token token=m.getSessionToken();android.support.v4.media.session.MediaControllerCompat existing=compatControllers.get(token);if(existing!=null)return existing;android.support.v4.media.session.MediaControllerCompat mc=new android.support.v4.media.session.MediaControllerCompat(app,android.support.v4.media.session.MediaSessionCompat.Token.fromToken(token));if(compatControllers.size()>=12){for(MediaSession.Token t:compatControllers.keySet()){try{compatControllers.get(t).unregisterCallback(compatCallbacks.get(t));}catch(Exception ignored){}}compatControllers.clear();compatCallbacks.clear();}
  android.support.v4.media.session.MediaControllerCompat.Callback cb=new android.support.v4.media.session.MediaControllerCompat.Callback(){
   @Override public void onSessionReady(){CoverWidget.refresh(app);}
   @Override public void onShuffleModeChanged(int mode){confirm(app,m,"shuffle",mode>0?1:mode);CoverWidget.refresh(app);}
   @Override public void onRepeatModeChanged(int mode){confirm(app,m,"repeat",mode==3?2:mode);CoverWidget.refresh(app);}
   @Override public void onSessionDestroyed(){compatControllers.remove(token);compatCallbacks.remove(token);CoverWidget.refresh(app);}
  };compatControllers.put(token,mc);compatCallbacks.put(token,cb);mc.registerCallback(cb,new Handler(Looper.getMainLooper()));return mc;}catch(Exception e){return null;}}
 static String modeKey(MediaController m,String mode){return "mode."+m.getPackageName()+"."+mode;}
 static String actionName(PlaybackState.CustomAction a){return (a.getAction()+" "+a.getName()).toLowerCase(java.util.Locale.ROOT);}
 static PlaybackState.CustomAction modeAction(MediaController m,String mode){if(m==null||m.getPlaybackState()==null)return null;for(PlaybackState.CustomAction a:m.getPlaybackState().getCustomActions()){String k=actionName(a);if(mode.equals("shuffle")?(k.contains("shuffle")||k.contains("перемеш")||k.contains("случайн")):(k.contains("repeat")||k.contains("повтор"))){return a;}}return null;}
 static int reportedMode(Context c,MediaController m,String mode){if(m==null)return -1;boolean shuffle=mode.equals("shuffle");android.support.v4.media.session.MediaControllerCompat mc=compat(c,m);if(mc!=null){int v=shuffle?mc.getShuffleMode():mc.getRepeatMode();if(v>=0)return shuffle?(v>0?1:0):(v==3?2:Math.min(v,2));}Bundle b=m.getExtras();if(b!=null)for(String k:b.keySet()){String low=k.toLowerCase(java.util.Locale.ROOT);if(!low.contains(mode))continue;Object v=b.get(k);if(v instanceof Boolean&&shuffle)return ((Boolean)v)?1:0;if(v instanceof Integer){int n=(Integer)v;if(n>=0&&n<=3)return shuffle?(n>0?1:0):(n==3?2:n);}}
  PlaybackState.CustomAction act=modeAction(m,mode);if(act!=null&&shuffle){String n=actionName(act);if(n.contains("disable")||n.contains("turn off")||n.contains("выключить"))return 1;if(n.contains("enable")||n.contains("turn on")||n.contains("включить"))return 0;}return -1;}
 static void confirm(Context c,MediaController m,String mode,int state){if(state<0)return;String k=modeKey(m,mode);if(prefs(c).getInt(k+".desired",-1)==state)prefs(c).edit().remove(k+".until").apply();}
 static boolean modePending(Context c,MediaController m,String mode){if(m==null)return false;String k=modeKey(m,mode);long until=prefs(c).getLong(k+".until",0);return until>SystemClock.elapsedRealtime();}
 static int displayMode(Context c,MediaController m,String mode){if(m==null)return -1;int actual=reportedMode(c,m,mode);if(actual>=0)confirm(c,m,mode,actual);String k=modeKey(m,mode);if(modePending(c,m,mode))return prefs(c).getInt(k+".desired",-1);return actual;}
 static int shuffleState(Context c,MediaController m){return displayMode(c,m,"shuffle");}
 static int repeatState(Context c,MediaController m){return displayMode(c,m,"repeat");}
 static int shuffleIcon(Context c,MediaController m){int v=shuffleState(c,m);if(modePending(c,m,"shuffle"))return v==1?R.drawable.ic_shuffle_pending_on:R.drawable.ic_shuffle_pending_off;return v==1?R.drawable.ic_shuffle_on:v==0?R.drawable.ic_shuffle:R.drawable.ic_shuffle_unknown;}
 static int repeatIcon(Context c,MediaController m){int v=repeatState(c,m);if(modePending(c,m,"repeat"))return v==1?R.drawable.ic_repeat_one_pending:v==2?R.drawable.ic_repeat_all_pending:R.drawable.ic_repeat_off_pending;return v==1?R.drawable.ic_repeat_one:v==2?R.drawable.ic_repeat_all:v==0?R.drawable.ic_repeat_off:R.drawable.ic_repeat_unknown;}
 static String modeDescription(Context c,MediaController m,String mode){int v=displayMode(c,m,mode);String label=mode.equals("shuffle")?(v==1?"Перемешивание включено":v==0?"Перемешивание выключено":"Состояние перемешивания неизвестно"):(v==0?"Плейлист один раз":v==1?"Повтор композиции":v==2?"Повтор плейлиста":"Состояние повтора неизвестно");return label+(modePending(c,m,mode)?", ожидается подтверждение плеера":"");}
 static boolean changeMode(Context c,MediaController m,String mode){if(m==null)return false;boolean shuffle=mode.equals("shuffle");String k=modeKey(m,mode);int state=displayMode(c,m,mode);if(state<0)state=prefs(c).getInt(k+".desired",0);int desired=shuffle?(state==0?1:0):(state==0?2:state==2?1:0);
  try{PlaybackState.CustomAction act=modeAction(m,mode);android.support.v4.media.session.MediaControllerCompat mc=compat(c,m);
   if(act!=null&&reportedMode(c,m,mode)<0){m.getTransportControls().sendCustomAction(act,null);}else if(mc!=null){if(shuffle)mc.getTransportControls().setShuffleMode(desired);else mc.getTransportControls().setRepeatMode(desired);}else if(act!=null){m.getTransportControls().sendCustomAction(act,null);}else return false;
   prefs(c).edit().putInt(k+".desired",desired).putLong(k+".until",SystemClock.elapsedRealtime()+5000).apply();
   Context app=c.getApplicationContext();Handler h=new Handler(Looper.getMainLooper());h.postDelayed(()->CoverWidget.refresh(app),400);h.postDelayed(()->CoverWidget.refresh(app),1400);h.postDelayed(()->CoverWidget.refresh(app),5100);return true;
  }catch(Exception e){return false;}}
 static boolean shuffle(Context c,MediaController m){return changeMode(c,m,"shuffle");}
 static ComponentName listener(Context c){return new ComponentName(c,SessionListener.class);}
 static List<MediaController> all(Context c){try{return c.getSystemService(MediaSessionManager.class).getActiveSessions(listener(c));}catch(SecurityException e){return Collections.emptyList();}}
 static boolean localCandidate(MediaController m){for(String p:PACKAGES)if(p.equals(m.getPackageName()))return false; PlaybackState s=m.getPlaybackState();return s!=null&&(s.getState()==PlaybackState.STATE_PLAYING||s.getState()==PlaybackState.STATE_PAUSED||s.getState()==PlaybackState.STATE_BUFFERING||m.getMetadata()!=null);}
 static MediaController localController(Context c,List<MediaController> list){
  android.content.SharedPreferences prefs=c.getSharedPreferences("settings",0);String last=prefs.getString("localPlayerPackage","");MediaController active=null,previous=null,paused=null;
  for(MediaController m:list){if(!localCandidate(m))continue;if(playing(m)){active=m;if(last.equals(m.getPackageName()))break;}else if(last.equals(m.getPackageName()))previous=m;else if(paused==null)paused=m;}
  MediaController chosen=active!=null?active:previous!=null?previous:paused;
  if(chosen!=null&&!chosen.getPackageName().equals(last))prefs.edit().putString("localPlayerPackage",chosen.getPackageName()).apply();
  return chosen;
 }
 static MediaController controller(Context c){int i=selected(c);List<MediaController> list=all(c);if(i==0)return localController(c,list);for(MediaController m:list)if(PACKAGES[i].equals(m.getPackageName()))return m;return null;}
 static boolean accessGranted(Context c){return c.getSystemService(android.app.NotificationManager.class).isNotificationListenerAccessGranted(listener(c));}
 static String playerName(Context c,MediaController m){if(m==null)return "";try{return c.getPackageManager().getApplicationLabel(c.getPackageManager().getApplicationInfo(m.getPackageName(),0)).toString();}catch(Exception e){return "Текущий плеер";}}
 static boolean mediaKey(MediaController m,int code){long now=SystemClock.uptimeMillis();boolean down=m.dispatchMediaButtonEvent(new android.view.KeyEvent(now,now,android.view.KeyEvent.ACTION_DOWN,code,0));m.dispatchMediaButtonEvent(new android.view.KeyEvent(now,now,android.view.KeyEvent.ACTION_UP,code,0));return down;}

 static boolean playing(MediaController m){return m!=null&&m.getPlaybackState()!=null&&m.getPlaybackState().getState()==PlaybackState.STATE_PLAYING;}
 static String meta(MediaController m,String key,String fallback){MediaMetadata d=m==null?null:m.getMetadata();String s=d==null?null:d.getString(key);return s==null||s.isEmpty()?fallback:s;}
 static long duration(MediaController m){return m==null||m.getMetadata()==null?0:m.getMetadata().getLong(MediaMetadata.METADATA_KEY_DURATION);}
 static long position(MediaController m){PlaybackState s=m==null?null:m.getPlaybackState();if(s==null)return 0;long p=s.getPosition();if(playing(m)&&s.getLastPositionUpdateTime()>0)p+=(long)((SystemClock.elapsedRealtime()-s.getLastPositionUpdateTime())*s.getPlaybackSpeed());return Math.max(0,duration(m)>0?Math.min(p,duration(m)):p);}
 static Bitmap artwork(MediaController m){MediaMetadata d=m==null?null:m.getMetadata();if(d==null)return null;Bitmap b=d.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);if(b==null)b=d.getBitmap(MediaMetadata.METADATA_KEY_ART);if(b==null)b=d.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);return b;}
 static boolean command(Context c,String a){MediaController m=controller(c);if(m==null)return false;MediaController.TransportControls t=m.getTransportControls();switch(a){case "shuffle":return shuffle(c,m);case "repeat":return changeMode(c,m,"repeat");case "play":clearPending(c);if(playing(m))t.pause();else t.play();break;case "prev":if(selected(c)==0&&m.getPlaybackState()!=null&&(m.getPlaybackState().getActions()&PlaybackState.ACTION_SKIP_TO_PREVIOUS)==0)return mediaKey(m,android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS);t.skipToPrevious();break;case "next":if(selected(c)==0&&m.getPlaybackState()!=null&&(m.getPlaybackState().getActions()&PlaybackState.ACTION_SKIP_TO_NEXT)==0)return mediaKey(m,android.view.KeyEvent.KEYCODE_MEDIA_NEXT);t.skipToNext();break;default:return false;}return true;}
 static boolean canSeek(MediaController m){return m!=null&&m.getPlaybackState()!=null&&(m.getPlaybackState().getActions()&PlaybackState.ACTION_SEEK_TO)!=0;}
}
