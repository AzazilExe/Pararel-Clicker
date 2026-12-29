package com.pararelclicker;
import java.util.Random;
final class Variation {
 private final Random rng=new Random();
 int x,y,endX,endY;
 static int defaultMs(String key){return "duration".equals(key)?25:50;}
 static int parse(String text,int min){
  try{
   int ms=Integer.parseInt(text);
   return Math.max(min,ms);
  }catch(NumberFormatException invalid){return min;}
 }
 long sampleUs(int baseMs){return (baseMs-5)*1000L+500*rng.nextInt(21);}
 void shift(int radius){
 if(radius==0){x=y=endX=endY=0;return;}
 int oldX=x,oldY=y;
 do{
 x=rng.nextInt(2*radius+1)-radius;
 y=rng.nextInt(2*radius+1)-radius;
 }while(x*x+y*y>radius*radius||(oldX==x&&oldY==y));
 do{
 endX=x+rng.nextInt(3)-1;
 endY=y+rng.nextInt(3)-1;
 }while(endX*endX+endY*endY>radius*radius||(endX==x&&endY==y));
 }
}
