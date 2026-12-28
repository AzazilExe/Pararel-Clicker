package com.pararelclicker;
import java.util.concurrent.*;
final class TapLoop {
 interface Sink {void send(String command);}
 final Sink sink;
 final ScheduledThreadPoolExecutor clock=new ScheduledThreadPoolExecutor(1);
 int epoch;
 TapLoop(Sink sink){this.sink=sink;clock.setKeepAliveTime(10,TimeUnit.SECONDS);clock.allowCoreThreadTimeOut(true);}
 static final class Target {
  final int id,radius,w,h,rotation,delayMs,durationMs,repeat;
  final String up;
  final double cx,cy;
  final Variation random=new Variation();
  Target(int id,int radius,double cx,double cy,int w,int h,int rotation,int delayMs,int durationMs,int repeat){
   this.repeat=repeat;
   this.durationMs=durationMs;
   this.delayMs=delayMs;
   this.id=id;up="U "+id+"\n";this.radius=radius;this.cx=cx;this.cy=cy;this.w=w;this.h=h;this.rotation=rotation;
  }
  String point(int dx,int dy){
   double x=Math.max(0,Math.min(1,(cx+dx)/w)),y=Math.max(0,Math.min(1,(cy+dy)/h));
   double u=x,v=y;
   switch(rotation){
    case 1:u=1-y;v=x;break;
    case 2:u=1-x;v=1-y;break;
    case 3:u=y;v=1-x;break;
   }
   return " "+Math.round(u*100000)+" "+Math.round(v*100000);
  }
 }
 synchronized void start(Target[] targets){
  int session=++epoch;
  if(targets.length>0)clock.execute(()->press(targets,0,session,1));
 }
 synchronized void press(Target[] targets,int index,int session,int click){
  if(epoch!=session)return;
  Target t=targets[index];
  Variation o=t.random;
  long durationUs=o.sampleUs(t.durationMs);
  o.shift(t.radius);
  sink.send("D "+t.id+t.point(o.x,o.y)+"\n");
  String move="M "+t.id+t.point(o.endX,o.endY)+"\n";
  clock.schedule(()->move(session,move),durationUs/2,TimeUnit.MICROSECONDS);
  clock.schedule(()->lift(targets,index,session,click),durationUs,TimeUnit.MICROSECONDS);
 }
 synchronized void move(int session,String command){if(epoch==session)sink.send(command);}
 synchronized void lift(Target[] targets,int index,int session,int click){
  if(epoch!=session)return;
  Target t=targets[index];
  sink.send(t.up);
  boolean more=click<t.repeat;
  int next=more?index:(index+1)%targets.length;
  clock.schedule(()->press(targets,next,session,more?click+1:1),t.random.sampleUs(t.delayMs),TimeUnit.MICROSECONDS);
 }
 synchronized void stop(){epoch++;clock.getQueue().clear();sink.send("S\n");}
 synchronized void close(){epoch++;clock.shutdownNow();}
}
