package com.pararelclicker;
import java.util.*;
class Sequential {
 public static void main(String[] args)throws Exception{
 assert Variation.DEFAULT_MS==50;
 List<String> trace=new ArrayList<>();
 TapLoop loop=new TapLoop(trace::add);
 TapLoop.Target[] targets=new TapLoop.Target[6];
 for(int i=0;i<6;i++)targets[i]=new TapLoop.Target(i,35,200+i*90,400,1080,2400,0,5+i*18,25+i*5);
 try{
 for(int n=0;n<=6;n++){
 trace.clear();
 TapLoop.Target[] set=Arrays.copyOf(targets,n);
 loop.start(set);Thread.sleep(130+240*n);loop.stop();
 int size=trace.size();Thread.sleep(25);assert trace.size()==size;
 int active=-1,presses=0;
 for(String line:trace){
  if(line.startsWith("S")){active=-1;continue;}
  int id=line.charAt(2)-48;
  if(line.startsWith("D")){
   assert active==-1 && id==presses%n;
   active=id;presses++;
  }else{
   assert id==active;
   if(line.startsWith("U"))active=-1;
  }
 }
 assert n==0?presses==0:presses>=n*2;
 System.out.println(n+" targets, "+presses+" sequential presses");
 }
 trace.clear();loop.start(targets);Thread.sleep(10);loop.stop();Thread.sleep(150);
 assert trace.size()==1&&trace.get(0).startsWith("S");
 }finally{loop.close();}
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
