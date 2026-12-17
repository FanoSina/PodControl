import it.podcontrol.Protocol;
import java.util.*;
public class ProtocolTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
 var battery=Protocol.batteries(Protocol.hex("04 00 04 00 04 00 03 02 01 64 02 01 04 01 63 01 01 08 01 11 02 01"));
 check(battery.size()==3);check(battery.get(0).component()==2&&battery.get(0).level()==100);check(battery.get(1).component()==4&&battery.get(1).level()==99&&battery.get(1).status()==1);check(battery.get(2).level()==17);
 check(Protocol.batteries(Protocol.hex("04 00 04 00 04 00 03 02")).isEmpty());
 check(Protocol.batteries(Protocol.hex("04 00 04 00 04 00 01 08 01 ff 04 01")).get(0).level()==-1);
 check(Protocol.readSetting(Protocol.setting(0x0d,3),0x0d)==3);check(Protocol.readSetting(Protocol.setting(0x28,2),0x0d)==-1);
 check(Protocol.earCount(Protocol.hex("04 00 04 00 06 00 00 01"))==1);check(Protocol.earCount(new byte[0])==-1);
 for(int key:new int[]{0x26,0x25,0x1b,0x34,0x31}){check(Protocol.readSetting(Protocol.setting(key,1),key)==1);check(Protocol.readSetting(Protocol.setting(key,2),key)==2);}
 check(!Protocol.validResponse(null));check(!Protocol.validResponse(Protocol.hex("04 00 04 00 09 00")));check(!Protocol.validResponse(Protocol.hex("04 00 04 00 04 00 03 02")));check(Protocol.validResponse(Protocol.setting(0x01,0)));check(Protocol.validResponse(Protocol.hex("04 00 04 00 06 00 01 00")));check(Arrays.equals(Protocol.setting(0x0d,2),Protocol.hex("04 00 04 00 09 00 0d 02 00 00 00")));check(Protocol.readSetting(Protocol.setting(0x17,0),0x17)==0);check(Protocol.readSetting(Protocol.setting(0x23,2),0x23)==2);System.out.println("ProtocolTest: 27 verifiche superate");
 }
}