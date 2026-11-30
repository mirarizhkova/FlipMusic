package com.flipmusic.player;
import android.content.*; import android.media.*; import android.media.session.*; import android.os.*; import android.graphics.Bitmap; import java.util.*;
final class Sessions {
 static final String[] PACKAGES={"com.flipmusic.player","com.spotify.music","com.google.android.apps.youtube.music","ru.yandex.music"};
 static final String[] NAMES={"Свои файлы","Spotify","YouTube Music","Яндекс Музыка"};
 static int selected(Context c){return c.getSharedPreferences("settings",0).getInt("source",0);}
 static void select(Context c,int i){c.getSharedPreferences("settings",0).edit().putInt("source",i).apply();CoverWidget.refresh(c);}
 static ComponentName listener(Context c){return new ComponentName(c,SessionListener.class);}
 static List<MediaController> all(Context c){try{return c.getSystemService(MediaSessionManager.class).getActiveSessions(listener(c));}catch(SecurityException e){return Collections.emptyList();}}
 static MediaController controller(Context c){int i=selected(c); if(i==0 && LocalPlayer.session!=null)return LocalPlayer.session.getController(); for(MediaController m:all(c))if(PACKAGES[i].equals(m.getPackageName()))return m;return null;}
 static boolean playing(MediaController m){return m!=null&&m.getPlaybackState()!=null&&m.getPlaybackState().getState()==PlaybackState.STATE_PLAYING;}
 static String meta(MediaController m,String key,String fallback){MediaMetadata d=m==null?null:m.getMetadata();String s=d==null?null:d.getString(key);return s==null||s.isEmpty()?fallback:s;}
 static long duration(MediaController m){return m==null||m.getMetadata()==null?0:m.getMetadata().getLong(MediaMetadata.METADATA_KEY_DURATION);}
 static long position(MediaController m){PlaybackState s=m==null?null:m.getPlaybackState();if(s==null)return 0;long p=s.getPosition();if(playing(m)&&s.getLastPositionUpdateTime()>0)p+=(long)((SystemClock.elapsedRealtime()-s.getLastPositionUpdateTime())*s.getPlaybackSpeed());return Math.max(0,duration(m)>0?Math.min(p,duration(m)):p);}
 static Bitmap artwork(MediaController m){MediaMetadata d=m==null?null:m.getMetadata();if(d==null)return null;Bitmap b=d.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);if(b==null)b=d.getBitmap(MediaMetadata.METADATA_KEY_ART);if(b==null)b=d.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);return b;}
 static boolean command(Context c,String a){MediaController m=controller(c);if(m==null)return false;MediaController.TransportControls t=m.getTransportControls();switch(a){case "play":if(playing(m))t.pause();else t.play();break;case "prev":t.skipToPrevious();break;case "next":t.skipToNext();break;default:return false;}return true;}
 static boolean canSeek(MediaController m){return m!=null&&m.getPlaybackState()!=null&&(m.getPlaybackState().getActions()&PlaybackState.ACTION_SEEK_TO)!=0;}
}
