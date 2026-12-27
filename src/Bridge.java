package com.pararelclicker;
import android.os.*;
import android.view.*;
import java.io.*;
import java.util.*;
import java.util.regex.*;
import java.lang.reflect.Method;
import java.nio.*;
public class Bridge extends Binder {
 private android.content.Context app;
 static String overlayCommand(int uid){
 return "/system/bin/cmd appops set --user "+(uid/100000)+" com.pararelclicker SYSTEM_ALERT_WINDOW allow";
 }
 public Bridge(){}
 public Bridge(android.content.Context context){app=context;}
 java.lang.Process root;
 volatile boolean ended;
 volatile int gen;
 int rotation,width,height,owner=-1,track;
 double cx,cy,rx,ry;
  PrintWriter writer;
 Object manager; Method inject;
 InputStream device;
 public boolean onTransact(int code,Parcel data,Parcel reply,int flags)throws RemoteException{
 if(code==16777114){shutdown();System.exit(0);return true;}
 if(code!=1)return super.onTransact(code,data,reply,flags);
 data.enforceInterface("com.pararelclicker.Bridge");
 ParcelFileDescriptor in=ParcelFileDescriptor.CREATOR.createFromParcel(data);
 ParcelFileDescriptor out=ParcelFileDescriptor.CREATOR.createFromParcel(data);
 String binary=app==null?data.readString():app.getApplicationInfo().nativeLibraryDir+"/libtap.so";
 int caller=Binder.getCallingUid();
 new Thread(()->serve(new ParcelFileDescriptor.AutoCloseInputStream(in),new ParcelFileDescriptor.AutoCloseOutputStream(out),binary,caller)).start();
 reply.writeNoException();return true;
 }
 void shutdown(){
 ended=true;gen=0;releaseTouch();
 try{if(device!=null)device.close();}catch(Exception ignored){}
 if(root!=null)root.destroy();
 }
 void serve(InputStream in,OutputStream out,String binary,int caller){
 writer=new PrintWriter(out,true);
 try{
 java.lang.Process grant=new ProcessBuilder("/system/bin/sh","-c",overlayCommand(caller)+" </dev/null >/dev/null 2>&1").start();
 if(grant.waitFor()!=0){writer.println("OVERLAY_ERROR");return;}
 if(android.os.Process.myUid()==0){
 if(app==null&&(!binary.matches("/data/app/[a-zA-Z0-9_+=~/.-]*com[.]pararelclicker-[a-zA-Z0-9_+=-]+/lib/arm64/libtap[.]so")||binary.contains("..")))throw new IOException();
 root=new ProcessBuilder(binary).start();
 new Thread(()->{try{copy(root.getInputStream(),out);}catch(Exception ignored){}finally{try{out.close();}catch(Exception ignored){}}}).start();
 copy(in,root.getOutputStream());root.getOutputStream().close();root.waitFor();return;
 }
 openInput();
 Class<?> type=Class.forName(Build.VERSION.SDK_INT>=34?"android.hardware.input.InputManagerGlobal":"android.hardware.input.InputManager");
 manager=type.getMethod("getInstance").invoke(null);
 inject=type.getMethod("injectInputEvent",InputEvent.class,int.class);
 props[0].id=0;props[0].toolType=MotionEvent.TOOL_TYPE_FINGER;
 new Thread(this::listen).start();
 writer.println("READY");
 BufferedReader reader=new BufferedReader(new InputStreamReader(in));String line;
 while(!ended&&(line=reader.readLine())!=null){
 String[] a=line.split(" ");
 if(a[0].equals("H")){synchronized(this){
 releaseTouch();owner=-1;
 if(a.length!=9)throw new IOException();
 width=Integer.parseInt(a[2]);height=Integer.parseInt(a[3]);rotation=Integer.parseInt(a[4]);
 cx=Integer.parseInt(a[5]);cy=Integer.parseInt(a[6]);
 rx=Integer.parseInt(a[7]);ry=Integer.parseInt(a[8]);
 if(rx<=0||ry<=0)throw new IOException();
 gen=Integer.parseInt(a[1]);
 }}else if(a[0].equals("E")){synchronized(this){gen=0;releaseTouch();owner=-1;}}
 else command(a);
 }
 }catch(Throwable e){writer.println("BRIDGE_ERROR");}
 finally{shutdown();writer.close();try{in.close();}catch(Exception ignored){}}
 }
 void copy(InputStream a,OutputStream b)throws IOException{byte[] buf=new byte[512];int n;while((n=a.read(buf))!=-1){b.write(buf,0,n);b.flush();}}
 int minX,minY,maxX,maxY;
 boolean axis(String block,String code){
 Matcher m=Pattern.compile("\\b"+code+"\\s*:\\s*value[^\\n]*?min\\s+(-?\\d+),\\s*max\\s+(-?\\d+)",Pattern.CASE_INSENSITIVE).matcher(block);
 if(!m.find())return false;
 int lo=Integer.parseInt(m.group(1)),hi=Integer.parseInt(m.group(2));
 if(code.equals("0035")){minX=lo;maxX=hi;}else{minY=lo;maxY=hi;}
 return hi>lo;
 }
 void openInput()throws Exception{
 java.lang.Process scan=new ProcessBuilder("/system/bin/getevent","-p").redirectErrorStream(true).start();
 BufferedReader br=new BufferedReader(new InputStreamReader(scan.getInputStream()));
 StringBuilder all=new StringBuilder();String row;while((row=br.readLine())!=null)all.append(row).append('\n');scan.waitFor();
 for(String block:all.toString().split("add device ")){
 Matcher path=Pattern.compile("/dev/input/event[0-9]+").matcher(block);
 if(path.find()&&block.toLowerCase(Locale.ROOT).contains("002f")&&block.contains("0039")&&axis(block,"0035")&&axis(block,"0036")){
 device=new FileInputStream(path.group());return;
 }}
 throw new IOException();
 }
 int[] xs=new int[64],ys=new int[64],ids=new int[64],prev=new int[64];
 synchronized void sync(){
 if(gen!=0){
 if(owner>=0&&ids[owner]!=track){
 owner=-1;releaseTouch();writer.println("UP "+gen);
 }
 if(owner<0)for(int i=0;i<ids.length;i++){
 if(ids[i]<0||prev[i]==ids[i])continue;
 double x=((xs[i]-minX)*100000.0/(maxX-minX)-cx)/rx,y=((ys[i]-minY)*100000.0/(maxY-minY)-cy)/ry;
 if(x*x+y*y<=1){owner=i;track=ids[i];writer.println("DOWN "+gen);break;}
 }
 }
 System.arraycopy(ids,0,prev,0,64);
 }
 void listen(){
 Arrays.fill(ids,-1);Arrays.fill(prev,-1);
 boolean active=false,changed=false;
 int slot=0,len=android.os.Process.is64Bit()?24:16;
 byte[] data=new byte[64*len];ByteBuffer b=ByteBuffer.wrap(data).order(ByteOrder.nativeOrder());
 try{
 while(!ended){
 int count=device.read(data);if(count<0||count%len!=0)break;
 if(gen==0){if(active){Arrays.fill(ids,-1);Arrays.fill(prev,-1);active=changed=false;}continue;}
 active=true;
 for(int j=len-8;j<count;j+=len){
 int t=b.getShort(j),code=b.getShort(j+2),value=b.getInt(j+4);
 if(t==0&&code==0){if(changed)sync();changed=false;}
 else if(t==0&&code==3){Arrays.fill(ids,-1);sync();}
 else if(t==3){
 if(code==47)slot=value;
 else if(slot>=0&&slot<64){
 if(code==57){ids[slot]=value;changed=true;}
 if(code==53)xs[slot]=value;
 if(code==54)ys[slot]=value;
 }}
 }}
 }catch(Exception ignored){}
 if(!ended){gen=0;releaseTouch();writer.println("BRIDGE_ERROR");}
 }
 final MotionEvent.PointerProperties[] props={new MotionEvent.PointerProperties()};
 final MotionEvent.PointerCoords[] coords={new MotionEvent.PointerCoords()};
 int active=-1;
 long started;
 void event(int action)throws Exception{
 MotionEvent ev=MotionEvent.obtain(started,SystemClock.uptimeMillis(),action,1,props,coords,0,0,1,1,0,0,InputDevice.SOURCE_TOUCHSCREEN,0);
 try{if(!Boolean.TRUE.equals(inject.invoke(manager,ev,0)))throw new IOException();}finally{ev.recycle();}
 }
 void position(String[] a){
 MotionEvent.PointerCoords p=coords[0];
 float x=Integer.parseInt(a[2])/100000f,y=Integer.parseInt(a[3])/100000f;
 p.x=width*(rotation==1?y:rotation==2?1-x:rotation==3?1-y:x);
 p.y=height*(rotation==1?1-x:rotation==2?1-y:rotation==3?x:y);
 p.pressure=1;p.size=.08f;
 }
 synchronized void releaseTouch(){
 if(active<0)return;
 coords[0].pressure=0;
 try{event(MotionEvent.ACTION_UP);}
 catch(Exception failure){try{event(MotionEvent.ACTION_CANCEL);}catch(Exception ignored){}}
 active=-1;
 }
 synchronized void command(String[] a)throws Exception{
 if(a[0].equals("S")){releaseTouch();return;}
 if(gen==0||owner<0||a.length<2)return;
 int id=Integer.parseInt(a[1]);if(id<0||id>=6)return;
 if(a[0].equals("U")){if(active==id)releaseTouch();return;}
 if(a.length!=4)return;
 if(a[0].equals("M")&&active==id){
 position(a);event(MotionEvent.ACTION_MOVE);
 }else if(a[0].equals("D")&&active<0){
 started=SystemClock.uptimeMillis();
 position(a);event(MotionEvent.ACTION_DOWN);active=id;
 }
 }
}
