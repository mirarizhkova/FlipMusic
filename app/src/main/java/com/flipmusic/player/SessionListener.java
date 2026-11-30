package com.flipmusic.player;
import android.service.notification.*; import android.media.session.*; import android.content.*; import android.os.*; import java.util.*;
public class SessionListener extends NotificationListenerService {
 private final Handler h=new Handler(Looper.getMainLooper()); private final Map<MediaController,MediaController.Callback> watched=new HashMap<>();
 private MediaSessionManager manager; private final MediaSessionManager.OnActiveSessionsChangedListener changed=this::watch;
 @Override public void onListenerConnected(){super.onListenerConnected();manager=getSystemService(MediaSessionManager.class);try{manager.addOnActiveSessionsChangedListener(changed,Sessions.listener(this),h);watch(Sessions.all(this));}catch(SecurityException ignored){}}
 private void watch(List<MediaController> list){for(Map.Entry<MediaController,MediaController.Callback> e:watched.entrySet())e.getKey().unregisterCallback(e.getValue());watched.clear();if(list!=null)for(MediaController m:list){MediaController.Callback cb=new MediaController.Callback(){@Override public void onMetadataChanged(android.media.MediaMetadata d){CoverWidget.refresh(SessionListener.this);}@Override public void onPlaybackStateChanged(PlaybackState s){CoverWidget.refresh(SessionListener.this);}};m.registerCallback(cb,h);watched.put(m,cb);}CoverWidget.refresh(this);}
 @Override public void onListenerDisconnected(){if(manager!=null)manager.removeOnActiveSessionsChangedListener(changed);watch(Collections.emptyList());super.onListenerDisconnected();}
}
