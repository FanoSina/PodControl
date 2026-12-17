package it.podcontrol;
import android.bluetooth.*;
import org.lsposed.hiddenapibypass.HiddenApiBypass;
import java.io.*;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.*;
@SuppressWarnings("MissingPermission")
final class Transport {
 interface Listener {void state(String message,boolean ready);void packet(byte[] b);}
 private final Listener listener;
 private final ExecutorService reads=Executors.newCachedThreadPool(),writes=Executors.newSingleThreadExecutor();
 private final ScheduledExecutorService timer=Executors.newSingleThreadScheduledExecutor();
 private volatile BluetoothSocket socket;private volatile int generation;private volatile boolean ready;
 Transport(Listener l){listener=l;}
 synchronized void disconnect(){generation++;ready=false;BluetoothSocket s=socket;socket=null;close(s);}
 private static void close(BluetoothSocket s){if(s!=null)try{s.close();}catch(IOException ignored){}}
 private static BluetoothSocket make(BluetoothAdapter adapter,BluetoothDevice d)throws Exception{
 try{return (BluetoothSocket)HiddenApiBypass.invoke(BluetoothDevice.class,d,"createL2capSocket",0x1001);}catch(Exception ignored){}
 android.os.ParcelUuid pu=new android.os.ParcelUuid(UUID.fromString("74ec2172-0bad-4d01-8f77-997b2be0722a"));
 Object[][] args={{3,-1,true,true,d,0x1001,pu},{adapter,3,-1,true,true,d,0x1001,pu},{d,3,-1,true,true,0x1001,pu},{3,-1,true,true,d,0x1001,pu,0},{adapter,3,-1,true,true,d,0x1001,pu,0}};
 Exception last=null;for(Object[] a:args)try{return (BluetoothSocket)HiddenApiBypass.newInstance(BluetoothSocket.class,a);}catch(Exception e){last=e;}
 throw new IOException("Socket L2CAP classico non disponibile",last);}
 synchronized void connect(BluetoothAdapter adapter,BluetoothDevice device,boolean advanced){
 disconnect();final int token=generation;listener.state("Connessione al protocollo AirPods…",false);
 reads.execute(()->{BluetoothSocket local=null;ScheduledFuture<?> timeout=null;
 try{local=make(adapter,device);final BluetoothSocket attempt=local;synchronized(this){if(token!=generation){close(local);return;}socket=local;}
 timeout=timer.schedule(()->close(attempt),15,TimeUnit.SECONDS);local.connect();OutputStream out=local.getOutputStream();out.write(Protocol.handshake());out.flush();if(advanced){out.write(Protocol.features());out.flush();}out.write(Protocol.subscribe());out.flush();
 byte[] buf=new byte[4096];InputStream in=local.getInputStream();boolean verified=false;
 while(token==generation){int n=in.read(buf);if(n<0)throw new EOFException("Canale chiuso");if(n==0)continue;byte[] p=Arrays.copyOf(buf,n);
 if(!verified&&Protocol.validResponse(p)){synchronized(this){if(token!=generation)return;ready=true;verified=true;listener.state("AirPods collegate · AAP",true);}timeout.cancel(false);}
 synchronized(this){if(token==generation)listener.packet(p);}}
 }catch(Exception|LinkageError e){synchronized(this){if(token==generation){ready=false;listener.state("AAP non disponibile: "+(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage()),false);}}}
 finally{if(timeout!=null)timeout.cancel(false);close(local);}});}
 void send(byte[] p){final int token=generation;final BluetoothSocket s=socket;if(!ready||s==null)return;writes.execute(()->{if(token!=generation)return;try{s.getOutputStream().write(p);s.getOutputStream().flush();}catch(IOException e){synchronized(this){if(token==generation){ready=false;close(s);listener.state("Invio non riuscito: riconnetti le AirPods",false);}}}});}
 void shutdown(){disconnect();reads.shutdownNow();writes.shutdownNow();timer.shutdownNow();}
}