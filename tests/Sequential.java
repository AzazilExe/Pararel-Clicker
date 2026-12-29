package com.pararelclicker;
import java.util.*;
class Sequential {
 public static void main(String[] args)throws Exception{
 assert Variation.defaultMs("delay")==50;
 assert Variation.defaultMs("duration")==25;
 List<String> trace=new ArrayList<>();
 TapLoop loop=new TapLoop(trace::add);
 TapLoop.Target[] targets=new TapLoop.Target[6];
 for(int i=0;i<6;i++)targets[i]=new TapLoop.Target(i,35,200+i*90,400,1080,2400,0,5+i*18,25+i*5,1);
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
 trace.clear();loop.start(targets);
 loop.clock.submit(()->{}).get();
 loop.stop();int stopped=trace.size();Thread.sleep(150);
 assert trace.get(0).startsWith("D 0 ") && trace.get(stopped-1).startsWith("S") && trace.size()==stopped;
 assert Variation.parse("0",1)==1 && Variation.parse("",1)==1 && Variation.parse("3",1)==3;
 TapLoop.Target[] pair={new TapLoop.Target(0,5,90,90,500,500,0,10,10,3),
                        new TapLoop.Target(1,5,180,180,500,500,0,10,10,2)};
 trace.clear();loop.start(pair);Thread.sleep(600);loop.stop();
 int clicks=0;
 for(String event:trace)if(event.startsWith("D ")){
  assert event.charAt(2)=="00011".charAt(clicks%5);
  clicks++;
 }
 assert clicks>=10;
 System.out.println("Repeat 3+2 passed: "+clicks);
 TapLoop.Target[] many=new TapLoop.Target[12];
 for(int i=0;i<many.length;i++)many[i]=new TapLoop.Target(i,5,90,90,500,500,0,6,6,1);
 trace.clear();loop.start(many);Thread.sleep(700);loop.stop();
 int seen=0;
 for(String event:trace)if(event.startsWith("D ")){
  assert Integer.parseInt(event.split(" ")[1])==seen%many.length;
  seen++;
 }
 assert seen>=24;
 System.out.println("12 targets passed: "+seen);
 }finally{loop.close();}
 for(String invalid:new String[]{"","0","1","2","3","4","-5","5.5","abc","2147483648"})assert Variation.parse(invalid,5)==5;
 for(int base:new int[]{5,6,17,40,Variation.defaultMs("delay"),Variation.defaultMs("duration"),99,100,125,1000,Integer.MAX_VALUE}){
 assert Variation.parse(""+base,5)==base;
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
