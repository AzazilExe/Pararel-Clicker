package id.hoyoslave.holdtap;
import java.util.*;
class Independent {
 public static void main(String[] args)throws Exception{
 assert Variation.DEFAULT_MS==50;
 List<String> trace=new ArrayList<>();
 TapLoop loop=new TapLoop(trace::add);
 TapLoop.Target[] targets=new TapLoop.Target[6];
 for(int i=0;i<6;i++)targets[i]=new TapLoop.Target(i,35,200+i*90,400,1080,2400,0,5+i*18,25+i*5);
 try{
 loop.start(targets);Thread.sleep(2050);loop.stop();
 int size=trace.size();Thread.sleep(85);assert trace.size()==size;
 loop.start(targets);Thread.sleep(7);loop.stop();Thread.sleep(60);
 }finally{loop.close();}
 boolean[] live=new boolean[6];int[] hits=new int[6];int active=0,peak=0;boolean partial=false;
 for(String line:trace){
 System.out.print(line);if(line.startsWith("S")){active=0;Arrays.fill(live,false);continue;}
 int i=line.charAt(2)-48;
 if(line.startsWith("D")){assert !live[i];live[i]=true;hits[i]++;if(hits[i]>1&&active>0)partial=true;active++;peak=Math.max(peak,active);}
 else if(line.startsWith("U")){assert live[i];live[i]=false;active--;}
 else assert live[i];
 }
 assert peak==6&&partial&&active==0;
 for(int i:hits)assert i>8;
 assert hits[0]>hits[5];System.err.println(Arrays.toString(hits));
 for(String invalid:new String[]{"","0","1","2","3","4","-5","5.5","abc","2147483648"})assert Variation.parseDelay(invalid)==-1;
 for(int base:new int[]{5,6,17,40,Variation.DEFAULT_MS,99,100,125,1000,Integer.MAX_VALUE}){
 assert Variation.parseDelay(""+base)==base;
 long min=(base-5L)*1000,max=(base+5L)*1000;
 boolean[] times=new boolean[21],durations=new boolean[21];
 for(int k=0;k<100000;k++){
 Variation v=targets[k%6].random;long t=v.sampleUs(base),d=v.sampleUs(base);
 assert t>=min&&t<=max&&d>=min&&d<=max&&t%500==0&&d%500==0;
 times[(int)((t-min)/500)]=true;durations[(int)((d-min)/500)]=true;
 }
 for(boolean hit:times)assert hit;
 for(boolean hit:durations)assert hit;
 }
 }
}
