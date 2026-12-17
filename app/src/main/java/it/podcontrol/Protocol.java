package it.podcontrol;
import java.util.ArrayList;
import java.util.List;
public final class Protocol {
 private Protocol() {}
 public static byte[] hex(String s){String[] parts=s.trim().split(" +");byte[] b=new byte[parts.length];for(int i=0;i<b.length;i++)b[i]=(byte)Integer.parseInt(parts[i],16);return b;}
 public static byte[] handshake(){return hex("00 00 04 00 01 00 02 00 00 00 00 00 00 00 00 00");}
 public static byte[] subscribe(){return hex("04 00 04 00 0f 00 ff ff ff ff");}
 public static byte[] features(){return hex("04 00 04 00 4d 00 ff 00 00 00 00 00 00 00");}
 public static byte[] setting(int key,int value){if(key<0||key>255||value<0||value>255)throw new IllegalArgumentException();return new byte[]{4,0,4,0,9,0,(byte)key,(byte)value,0,0,0};}
 public record Battery(int component,int level,int status){}
 public static boolean header(byte[] b,int type){return b!=null&&b.length>=6&&b[0]==4&&b[1]==0&&b[2]==4&&b[3]==0&&(b[4]&255)==type&&b[5]==0;}
 public static List<Battery> batteries(byte[] b){List<Battery> r=new ArrayList<>();if(!header(b,4)||b.length<7)return r;int n=b[6]&255;if(n>3||b.length<7+5*n)return r;for(int i=0;i<n;i++){int p=7+5*i,c=b[p]&255,l=b[p+2]&255,s=b[p+3]&255;if(c==2||c==4||c==8)r.add(new Battery(c,l<=100&&s!=4?l:-1,s));}return r;}
 public static boolean validResponse(byte[] b){return !batteries(b).isEmpty()||earCount(b)>=0||(header(b,9)&&b.length>=11);}
 public static int readSetting(byte[] b,int key){return header(b,9)&&b.length>=11&&(b[6]&255)==key?b[7]&255:-1;}
 public static int earCount(byte[] b){if(!header(b,6)||b.length<8||b[6]<0||b[6]>2||b[7]<0||b[7]>2)return -1;return (b[6]==0?1:0)+(b[7]==0?1:0);}
}