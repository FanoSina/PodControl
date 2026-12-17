package it.podcontrol;
import android.Manifest;
import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import java.util.*;
@SuppressWarnings("MissingPermission")
public class PodService extends Service{
 static PodService active;
 static Transport.Listener observer;
 static final String CHANNEL="pods_connection",STOP="it.podcontrol.STOP";
 private final Handler main=new Handler(Looper.getMainLooper());
 private final Map<Integer,byte[]> latest=new LinkedHashMap<>();
 private Transport transport;private BluetoothDevice device;private BluetoothAdapter adapter;
 private boolean ready,stopping;private int retries,session;private String message="Nessuna connessione";
 private final int[] levels={-1,-1,-1};
 static void observe(Transport.Listener listener){observer=listener;if(active!=null)active.replay();else listener.state("Canale di controllo scollegato",false);}
 static void detach(Transport.Listener listener){if(observer==listener)observer=null;}
 static void send(byte[] p){if(active!=null&&active.ready)active.transport.send(p);}
 static void stop(Context c){c.stopService(new Intent(c,PodService.class));}
 private void replay(){if(observer!=null){observer.state(message,ready);if(ready)for(byte[] p:latest.values())observer.packet(p.clone());}}
 @Override public void onCreate(){super.onCreate();active=this;adapter=getSystemService(BluetoothManager.class).getAdapter();getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel(CHANNEL,"Connessione AirPods",NotificationManager.IMPORTANCE_LOW));}
 @Override public int onStartCommand(Intent intent,int flags,int id){
 if(intent==null||STOP.equals(intent.getAction())){stopSelf();return START_NOT_STICKY;}
 String address=intent.getStringExtra("address");
 if(adapter==null||!BluetoothAdapter.checkBluetoothAddress(address==null?"":address)||checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED){stopSelf();return START_NOT_STICKY;}
 try{startForeground(101,notification());device=adapter.getRemoteDevice(address);if(device.getBondState()!=BluetoothDevice.BOND_BONDED){stopSelf();return START_NOT_STICKY;}}
 catch(RuntimeException e){publish("Servizio non avviabile: "+e.getClass().getSimpleName(),false);stopSelf();return START_NOT_STICKY;}
 retries=0;begin();return START_NOT_STICKY;}
 private void begin(){main.removeCallbacksAndMessages(null);int token=++session;if(transport!=null)transport.shutdown();latest.clear();Arrays.fill(levels,-1);
 transport=new Transport(new Transport.Listener(){public void state(String s,boolean r){main.post(()->{if(stopping||session!=token)return;publish(s,r);if(r)retries=0;else if(s.startsWith("AAP non disponibile")||s.startsWith("Invio non riuscito")){if(retries<3){int delay=5*(++retries);publish(s+" · riprovo tra "+delay+" s",false);main.postDelayed(()->{if(!stopping&&session==token)begin();},delay*1000L);}else publish(s+" · apri app per riprovare",false);}});}public void packet(byte[] p){main.post(()->{if(!stopping&&session==token&&ready)receive(p);});}});
 publish("Connessione alle AirPods…",false);transport.connect(adapter,device,true);}
 private void receive(byte[] p){
 if(Protocol.header(p,4)&&!Protocol.batteries(p).isEmpty()){
 for(var b:Protocol.batteries(p)){int index=b.component()==4?0:b.component()==2?1:2;levels[index]=b.level();}
 var prefs=getSharedPreferences("battery",0).edit().putLong("timestamp",System.currentTimeMillis());for(int i=0;i<3;i++)prefs.putInt("b"+i,levels[i]);prefs.apply();BatteryWidget.refresh(this);
 for(var b:Protocol.batteries(p)){byte[] one=new byte[12];System.arraycopy(p,0,one,0,6);one[6]=1;int count=p[6]&255;for(int i=0;i<count;i++){int start=7+5*i;if((p[start]&255)==b.component()){System.arraycopy(p,start,one,7,5);break;}}latest.put(512+b.component(),one);}refreshNotification();
 }else if(Protocol.header(p,6)){latest.put(6,p.clone());}else if(Protocol.header(p,9)&&p.length>=11){latest.put(256+(p[6]&255),p.clone());}if(observer!=null)observer.packet(p);}
 private void publish(String s,boolean r){message=s;ready=r;if(!r){latest.clear();Arrays.fill(levels,-1);}if(observer!=null)observer.state(s,r);refreshNotification();}
 private Notification notification(){
 var open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
 var stop=PendingIntent.getService(this,1,new Intent(this,PodService.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
 String body=ready?"S "+BatteryWidget.format(levels[0])+" · D "+BatteryWidget.format(levels[1])+" · Custodia "+BatteryWidget.format(levels[2]):message;
 return new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.pod_foreground).setContentTitle("PodControl · AirPods Pro 3").setContentText(body).setStyle(new Notification.BigTextStyle().bigText(body)).setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true).addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,"Disconnetti",stop).build()).build();}
 private void refreshNotification(){if(!stopping)getSystemService(NotificationManager.class).notify(101,notification());}
 @Override public void onDestroy(){stopping=true;session++;main.removeCallbacksAndMessages(null);if(transport!=null)transport.shutdown();if(active==this){active=null;if(observer!=null)observer.state("Canale di controllo scollegato",false);}stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();}
 @Override public IBinder onBind(Intent intent){return null;}
}