package id.hoyoslave.holdtap;
import java.util.Random;
final class Variation {
 private final Random rng=new Random();
 int x,y,endX,endY;
 static final int DEFAULT_MS=50;
 static int parseDelay(String text){
  try{
   int ms=Integer.parseInt(text);
   return ms>=5?ms:-1;
  }catch(NumberFormatException invalid){return -1;}
 }
 int dwellUs(){return 45000+500*rng.nextInt(21);}
 long gapUs(int baseMs){return (baseMs-5)*1000L+500*rng.nextInt(21);}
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
