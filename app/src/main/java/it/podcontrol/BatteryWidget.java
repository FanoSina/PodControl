package it.podcontrol;
import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;
import java.text.DateFormat;
import java.util.Date;
public class BatteryWidget extends AppWidgetProvider{
 static void refresh(Context c){AppWidgetManager m=AppWidgetManager.getInstance(c);update(c,m,m.getAppWidgetIds(new ComponentName(c,BatteryWidget.class)));}
 static void update(Context c,AppWidgetManager m,int[] ids){
 var p=c.getSharedPreferences("battery",0);long timestamp=p.getLong("timestamp",0);
 RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.battery_widget);
 v.setTextViewText(R.id.widget_values,"S "+format(p.getInt("b0",-1))+"   D "+format(p.getInt("b1",-1))+"   C "+format(p.getInt("b2",-1)));
 v.setTextViewText(R.id.widget_status,timestamp==0?"Nessuna lettura · apri app":"Ultima lettura: "+DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(new Date(timestamp)));
 v.setOnClickPendingIntent(R.id.widget_root,PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));m.updateAppWidget(ids,v);}
 static String format(int v){return v<0?"—":v+"%";}
 @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){update(c,m,ids);}
}