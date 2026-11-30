package com.flipmusic.player;
import android.content.*;import android.graphics.*;import android.media.MediaMetadata;import android.media.session.MediaController;
final class PlayerVisual {
 static final int ACCENT=0xffff7918, WHITE=0xffffffff;
 static String source(Context c,MediaController m){int i=Sessions.selected(c);return i==0?"Этот телефон":Sessions.NAMES[i];}
 static String title(Context c,MediaController m){String saved=Sessions.last(c,Sessions.selected(c),"title");return Sessions.meta(m,MediaMetadata.METADATA_KEY_TITLE,saved.isEmpty()?"Выбери музыку":saved);}
 static String artist(Context c,MediaController m){String saved=Sessions.last(c,Sessions.selected(c),"artist");return Sessions.meta(m,MediaMetadata.METADATA_KEY_ARTIST,saved.isEmpty()?(m==null?(Sessions.selected(c)==0?"Запусти музыку в своём плеере":"Открой источник"):""):saved);}
 static Bitmap bar(long p,long d){Bitmap b=Bitmap.createBitmap(640,56,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);Paint paint=new Paint(3);float start=16,end=624,y=28,x=start+(end-start)*(d>0?Math.max(0,Math.min(1,p/(float)d)):0);paint.setColor(0x66ffffff);c.drawRoundRect(start,y-6,end,y+6,6,6,paint);paint.setColor(ACCENT);c.drawRoundRect(start,y-6,x,y+6,6,6,paint);paint.setColor(WHITE);c.drawCircle(x,y,16,paint);paint.setColor(ACCENT);c.drawCircle(x,y,11,paint);return b;}
 static Bitmap cover(MediaController m){Bitmap b=Sessions.artwork(m);if(b==null)return null;int w=b.getWidth(),h=b.getHeight();if(w<=640&&h<=640)return b;float scale=640f/Math.max(w,h);return Bitmap.createScaledBitmap(b,Math.max(1,Math.round(w*scale)),Math.max(1,Math.round(h*scale)),true);}
}
