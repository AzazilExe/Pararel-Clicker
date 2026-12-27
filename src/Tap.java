package id.hoyoslave.holdtap;
import android.app.*;
import android.os.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.view.WindowManager.LayoutParams;
import android.widget.*;
import java.io.*;

import rikka.shizuku.Shizuku;
public class Tap extends Service {
 Handler h=new Handler(Looper.getMainLooper());
 WindowManager wm; final Bundle prefs=new Bundle();
 LinearLayout panel;
 Point screen=new Point();boolean locked,ready;
 static final int BAR_WIDTH=212,BAR_HEIGHT=64;
 static final float OVERLAY_ALPHA=.75f;
 volatile boolean closed;
 volatile java.lang.Process proc;OutputStream out;
 int generation;  final java.util.ArrayList<Group> groups=new java.util.ArrayList<>();
 int dp(int i){return Math.round(i*getResources().getDisplayMetrics().density);}
 public IBinder onBind(Intent i){return null;}
 BroadcastReceiver off=new BroadcastReceiver(){public void onReceive(Context c,Intent i){stop();stopSelf();}};
 public void onCreate(){
 super.onCreate();
 NotificationManager nm=getSystemService(NotificationManager.class);
 nm.createNotificationChannel(new NotificationChannel("tap","Pararel Clicker",2));
 startForeground(1,new Notification.Builder(this,"tap").setSmallIcon(id.hoyoslave.holdtap.R.drawable.icon).setContentTitle("Pararel Clicker").setContentText("Open Pararel Clicker to switch off").setOngoing(true).build());
 registerReceiver(off,new IntentFilter(Intent.ACTION_SCREEN_OFF));
 wm=getSystemService(WindowManager.class);
 running=true;Main.refresh();
 }
 static boolean running;
 Shizuku.UserServiceArgs args;
 InputStream source;
 boolean started;
 ServiceConnection link=new ServiceConnection(){
 public void onServiceDisconnected(ComponentName name){if(!closed)stopSelf();}
 public void onServiceConnected(ComponentName name,IBinder binder){
 if(closed)return;
 Parcel data=Parcel.obtain(),reply=Parcel.obtain();
 try{
 ParcelFileDescriptor[] commands=ParcelFileDescriptor.createPipe(),events=ParcelFileDescriptor.createPipe();
 out=new ParcelFileDescriptor.AutoCloseOutputStream(commands[1]);source=new ParcelFileDescriptor.AutoCloseInputStream(events[0]);
 try{
 data.writeInterfaceToken("id.hoyoslave.holdtap.Bridge");
 commands[0].writeToParcel(data,0);events[1].writeToParcel(data,0);
 data.writeString(getApplicationInfo().nativeLibraryDir+"/libtap.so");
 if(!binder.transact(1,data,reply,0))throw new IOException();reply.readException();
 }finally{commands[0].close();events[1].close();}
 readEngine(true);
 }catch(Throwable e){toast("Could not connect to Shizuku");stopSelf();}
 finally{data.recycle();reply.recycle();}
 }
 };
 public int onStartCommand(Intent i,int flags,int id){
 if(started)return START_NOT_STICKY;
 started=true;
 if(i!=null&&i.getBooleanExtra("shizuku",false)){
 try{
 args=new Shizuku.UserServiceArgs(new ComponentName(this,Bridge.class)).daemon(false).processNameSuffix("touch").version(50);
 Shizuku.bindUserService(args,link);
 h.postDelayed(()->{if(!ready&&!closed){toast("Shizuku did not respond");stopSelf();}},15000);
 }catch(Throwable e){toast("Start Shizuku and allow Pararel Clicker");stopSelf();}
 }else readEngine(false);
 return START_NOT_STICKY;
 }
 void readEngine(boolean remote){
 new Thread(()->{
 String error=remote?"Shizuku could not access touch input":"Start Shizuku or grant root access";
 try{
 if(!remote){
 String grant=Bridge.overlayCommand(android.os.Process.myUid())+" </dev/null >/dev/null 2>&1 || { echo OVERLAY_ERROR; exit 1; }; ";
 proc=new ProcessBuilder("su","-c",grant+"exec '"+getApplicationInfo().nativeLibraryDir+"/libtap.so'").redirectErrorStream(true).start();
 if(closed){proc.destroy();return;}
 source=proc.getInputStream();out=proc.getOutputStream();}
 BufferedReader r=new BufferedReader(new InputStreamReader(source));
 String line;
 while((line=r.readLine())!=null){
 if(line.equals("OVERLAY_ERROR")){error="Could not grant overlay access with AppOps";break;}
 if(line.equals("NO"))error="No compatible touchscreen found";
 if(line.equals("BRIDGE_ERROR")){error="Shizuku touch input unavailable on this device";break;}
 if(line.equals("READY")){
 error="Touch input disconnected";
 h.post(()->{
 if(closed)return;
 if(!android.provider.Settings.canDrawOverlays(this)){
 toast("Overlay access is still blocked");stopSelf();return;
 }
 ready=true;show(false);
 });
 }
 if(line.startsWith("DOWN ")||line.startsWith("UP ")){
 String[] fields=line.split(" ");int id=Integer.parseInt(fields[1]),index=Integer.parseInt(fields[2]);
 boolean pressed=line.startsWith("DOWN ");
 h.post(()->{
 if(closed||!locked||generation!=id)return;
 if(index<0||index>=groups.size())return;
 Group g=groups.get(index);if(pressed)g.start();else g.stop();
 });
 }
 }
 }catch(Exception ignored){}
 String reason=error;h.post(()->{if(!closed){toast(reason);stopSelf();}});
 }).start();
 }

 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 void paint(View v,int fill,int edge){
 GradientDrawable d=new GradientDrawable();d.setCornerRadius(dp(100));d.setColor(fill);d.setStroke(dp(2),edge);v.setBackground(d);
 }
 TextView label(String s,int size){
 TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setGravity(Gravity.CENTER);v.setTypeface(Typeface.DEFAULT_BOLD);v.setTextColor(Style.text);return v;
 }
 LayoutParams lp(View v){return (LayoutParams)v.getLayoutParams();}
 String key(View v){return (screen.x>screen.y?"L":"P")+(v==panel?"bar":v.getTag().toString());}
 void limit(LayoutParams p){p.x=Math.max(0,Math.min(screen.x-p.width,p.x));p.y=Math.max(0,Math.min(screen.y-p.height,p.y));}
 void add(View v,int w,int a,int b){
 LayoutParams p=new LayoutParams(dp(w),dp(v==panel?44:w),2038,LayoutParams.FLAG_NOT_FOCUSABLE|LayoutParams.FLAG_NOT_TOUCH_MODAL|LayoutParams.FLAG_SPLIT_TOUCH|LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
 p.alpha=OVERLAY_ALPHA;
 p.gravity=Gravity.TOP|Gravity.LEFT;
 if(Build.VERSION.SDK_INT>=30){p.setFitInsetsTypes(0);p.layoutInDisplayCutoutMode=3;}
 // Retain the 44 dp reference for positions stored in previous versions.
 int shift=v==panel?0:dp(isHold(v)?64:44)/2-p.width/2;
 p.x=prefs.getInt(key(v)+"x",screen.x*a/100-p.width/2-shift)+shift;
 p.y=prefs.getInt(key(v)+"y",screen.y*b/100-p.height/2-shift)+shift;limit(p);
 if(v!=panel){
 boolean shown=isHold(v)||!locked;
 if(shown&&!locked)drag(v,v);else{if(!shown)p.alpha=0;p.flags|=LayoutParams.FLAG_NOT_TOUCHABLE;}
 }
 wm.addView(v,p);
 }
 void drag(View handle,View win){
 handle.setOnTouchListener(new View.OnTouchListener(){
 float x,y;int a,b;boolean moved;
 public boolean onTouch(View v,MotionEvent e){
 LayoutParams p=lp(win);
 switch(e.getActionMasked()){
 case 0:if(win==panel)v.setPressed(true);x=e.getRawX();y=e.getRawY();a=p.x;b=p.y;moved=false;break;
 case 2:int dx=Math.round(e.getRawX()-x),dy=Math.round(e.getRawY()-y);
 if(Math.abs(dx)+Math.abs(dy)>dp(4))moved=true;
 if(moved){p.x=a+dx;p.y=b+dy;limit(p);wm.updateViewLayout(win,p);}break;
 case 3:v.setPressed(false);break;
 case 1:v.setPressed(false);if(moved){
 if(locked&&win==panel){
 boolean blocked=blocked();
 if(blocked){p.x=a;p.y=b;wm.updateViewLayout(win,p);}
 }
 savePosition(win);
 }
 else if(win==panel){lock(!locked);}else if(!locked)choose(win);break;
 }return true;
 }});
 }
 void savePosition(View v){
 LayoutParams p=lp(v);
 int shift=v==panel?0:p.width/2-dp(isHold(v)?64:44)/2;
 String prefix=key(v);prefs.putInt(prefix+"x",p.x+shift);prefs.putInt(prefix+"y",p.y+shift);
 }
 int panelWidth(){return Math.min(BAR_WIDTH,(int)(screen.x/getResources().getDisplayMetrics().density)-8);}
 int modeWidth(){return dp(Math.min(84,Math.max(48,panelWidth()-128)));}
 int editPanelWidth(){return modeWidth()+dp(48)+2*dp(6)+4*dp(2);}
 EditText delayField,durationField;
 String timingTag;
 void commitField(EditText field,String key){
  int value=Variation.parseDelay(field.getText().toString());
  if(value<5)return;
  if(value==Main.defaultMs(this,key))prefs.remove(key+timingTag);
  else prefs.putInt(key+timingTag,value);
 }
 void finishInput(){
 if(delayField==null)return;
 commitField(delayField,"delay");commitField(durationField,"duration");
 lp(panel).softInputMode=0;
 getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(delayField.getWindowToken(),0);
 delayField.clearFocus();durationField.clearFocus();delayField=null;durationField=null;
 lp(panel).flags|=LayoutParams.FLAG_NOT_FOCUSABLE;
 }
 void layout(int rows){
 finishInput();
 panel.removeAllViews();
 panel.setOrientation(1);panel.setGravity(Gravity.CENTER);
 int pad=dp(6);
 panel.setPadding(pad,pad,pad,pad);
 panel.setBackground(Style.shape(Style.bg,dp(28)));
 LayoutParams p=lp(panel);p.width=locked?editPanelWidth():dp(panelWidth());p.height=dp(locked?BAR_HEIGHT:12+rows*52);p.alpha=OVERLAY_ALPHA;
 limit(p);wm.updateViewLayout(panel,p);
 }
 LinearLayout row(){
 LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER);panel.addView(r,-1,dp(52));return r;
 }
 void cell(LinearLayout r,View item,float weight){
 LinearLayout.LayoutParams spec=new LinearLayout.LayoutParams(0,dp(48),weight);
 spec.setMargins(dp(2),0,dp(2),0);
 r.addView(item,spec);
 }
 TextView action(LinearLayout r,String title,float weight,boolean primary,View.OnClickListener callback){
 TextView t=label(title,title.equals("−")||title.equals("+")?23:14);
 Style.button(t,primary,getResources().getDimensionPixelSize(primary?R.dimen.m3_sys_shape_corner_value_extra_large:R.dimen.m3_sys_shape_corner_value_medium));t.setOnClickListener(callback);cell(r,t,weight);return t;
 }
 void toolbar(){
 displayGroups();
 layout(locked?1:2);
 LinearLayout top=row();
 TextView mode=action(top,locked?"Edit":"Done",1.6f,true,v->lock(!locked));
 drag(mode,panel);
 LinearLayout right=rightControls(top,mode);
 if(locked){
 TextView close=action(right,"×",1,false,v->{closed=true;stop();stopSelf();});
 close.setTextSize(23);
 close.setContentDescription("Close Pararel Clicker");
 return;
 }
 countButtons(right,groups.get(0));
 LinearLayout bottom=row();
 action(bottom,"Save",1,false,v->profiles(true));action(bottom,"Load",1,false,v->profiles(false));
 }
 LinearLayout rightControls(LinearLayout row,TextView first){
 LinearLayout.LayoutParams button=(LinearLayout.LayoutParams)first.getLayoutParams();
 button.width=modeWidth();
 button.weight=0;
 first.setLayoutParams(button);
 LinearLayout area=new LinearLayout(this);
 area.setGravity(Gravity.CENTER_VERTICAL);
 row.addView(area,new LinearLayout.LayoutParams(0,dp(48),1f));
 return area;
 }
 void backRow(String title,View.OnClickListener callback){
 LinearLayout top=row();
 TextView back=action(top,"Back",1,true,callback);
 cell(rightControls(top,back),label(title,16),1);
 }
 void profiles(boolean save){
 layout(2);
 backRow(save?"Save profile":"Load profile",v->toolbar());
 LinearLayout options=row();
 for(int i=1;i<=3;i++){
 final int slot=i;
 SharedPreferences file=getSharedPreferences("preset"+i,0);
 boolean used=file.contains("holdCount")||file.contains("count");
 TextView option=action(options,"Slot "+i,1,false,v->{
 if(save&&used){layout(2);cell(row(),label("Replace slot "+slot+"?",16),1);LinearLayout r=row();
 action(r,"Cancel",1,false,b->profiles(true));action(r,"Replace",1,true,b->store(file,slot));}
 else if(save)store(file,slot);
 else if(used){h.post(()->{if(!closed){clear();load(file);show(false);toast("Loaded slot "+slot);}});}
 });
 if(!used&&!save){option.setEnabled(false);option.setTextColor(Style.muted);}
 }
 }
 void store(SharedPreferences file,int slot){
 for(Group g:groups){savePosition(g.hold);for(View t:g.targets)savePosition(t);}
 savePosition(panel);counts();
 SharedPreferences.Editor editor=file.edit().clear();
 for(String k:prefs.keySet())editor.putInt(k,prefs.getInt(k));
 editor.apply();toolbar();toast("Saved to slot "+slot);
 }
 void load(SharedPreferences file){
 prefs.clear();
 for(java.util.Map.Entry<String,?> e:file.getAll().entrySet())
 if(e.getValue() instanceof Integer && e.getKey().matches("holdCount|count|widthhold|(?:delay|duration)aim[2-6]?|[PL](bar|hold|aim[2-6]?)[xy]"))prefs.putInt(e.getKey(),(Integer)e.getValue());
 }
 void resetButton(View v){
 String tag=v.getTag().toString();
 prefs.remove("delay"+tag);prefs.remove("duration"+tag);prefs.remove("width"+tag);
 prefs.remove("P"+tag+"x");prefs.remove("P"+tag+"y");
 prefs.remove("L"+tag+"x");prefs.remove("L"+tag+"y");
 }
 static int normalize(int value){
 return (Math.max(24,Math.min(96,value))+1)/2*2;
 }
 int diameter(View view){
 return normalize(prefs.getInt("width"+view.getTag(),64));
 }
 void diameterSlider(View target){
 final int min=24,max=96,value=diameter(target);
 TextView t=label(value+"dp",13);
 LinearLayout r=row();
 r.setBackground(Style.shape(Style.card,dp(22)));
 t.setSingleLine(true);t.setAutoSizeTextTypeUniformWithConfiguration(9,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);r.addView(t,dp(46),dp(48));
 SeekBar bar=new Style.Slider(this);bar.setMax((max-min)/2);bar.setProgress((value-min)/2);
 r.setPadding(0,0,dp(8),0);cell(r,bar,1);
 bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
 boolean dragging;
 void persist(){prefs.putInt("width"+target.getTag(),min+2*bar.getProgress());savePosition(target);}
 public void onProgressChanged(SeekBar b,int i,boolean user){
 int width=min+2*i,size=dp(width);
 b.invalidate();t.setText(width+"dp");
 LayoutParams p=lp(target);int shift=p.width/2-size/2;
 p.x+=shift;p.y+=shift;p.width=p.height=size;limit(p);wm.updateViewLayout(target,p);
 if(!dragging)persist();
 }
 public void onStartTrackingTouch(SeekBar b){dragging=true;}
 public void onStopTrackingTouch(SeekBar b){dragging=false;persist();}
 });
 }
 void visibility(View v,boolean visible,boolean editable){
 LayoutParams p=lp(v);
 float alpha=visible?OVERLAY_ALPHA:0;
 if(p.alpha==alpha&&editable==((p.flags&LayoutParams.FLAG_NOT_TOUCHABLE)==0))return;
 p.alpha=alpha;
 if(editable){p.flags&=~LayoutParams.FLAG_NOT_TOUCHABLE;drag(v,v);}
 else{p.flags|=LayoutParams.FLAG_NOT_TOUCHABLE;v.setOnTouchListener(null);}
 wm.updateViewLayout(v,p);
 }
 void displayGroups(){
 for(Group g:groups){
 visibility(g.hold,true,!locked);
 for(View t:g.targets)visibility(t,!locked,!locked);
 }
 }
 void front(){
 LayoutParams p=lp(panel);wm.removeViewImmediate(panel);wm.addView(panel,p);
 }
 void countButtons(LinearLayout row,Group g){
 TextView minus=action(row,"−",1,false,v->{
 if(g.targets.isEmpty())return;
 View removed=g.targets.remove(g.targets.size()-1);
 resetButton(removed);detach(removed);counts();toolbar();
 });
 TextView plus=action(row,"+",1,false,v->{
 if(g.targets.size()>=6)return;
 g.addTarget(false);counts();front();toolbar();
 });
 minus.setEnabled(!g.targets.isEmpty());plus.setEnabled(g.targets.size()<6);
 minus.setContentDescription("Remove last target");plus.setContentDescription("Add target");
 minus.setTextColor(Style.text);plus.setTextColor(Style.text);
 }
 int timingFor(View v,String key){
 int ms=prefs.getInt(key+v.getTag(),0);
 return ms>=5?ms:Main.defaultMs(this,key);
 }
 boolean valid(EditText input){return Variation.parseDelay(input.getText().toString())>=5;}
 void choose(View v){
 layout(isHold(v)?2:3);
 if(isHold(v)){
 backRow("Hold",b->toolbar());diameterSlider(v);return;
 }
 timingTag=v.getTag().toString();
 backRow("Target "+((TextView)v).getText(),b->{
 if(!valid(delayField)||!valid(durationField))toast("Minimum 5 ms. Invalid values ignored.");
 toolbar();
 });
 delayField=timeField("Delay",timingFor(v,"delay"),true);
 durationField=timeField("Press",timingFor(v,"duration"),false);
 LayoutParams p=lp(panel);p.flags&=~LayoutParams.FLAG_NOT_FOCUSABLE;
 p.softInputMode=LayoutParams.SOFT_INPUT_ADJUST_PAN|LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE;
 wm.updateViewLayout(panel,p);delayField.requestFocus();
 }
 EditText timeField(String title,int value,boolean first){
 EditText input=new EditText(this);
 LinearLayout r=row();
 r.setBackground(Style.shape(Style.card,dp(22)));
 cell(r,label(title,14),1);
 input.setSingleLine(true);input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
 input.setImeOptions((first?android.view.inputmethod.EditorInfo.IME_ACTION_NEXT:android.view.inputmethod.EditorInfo.IME_ACTION_DONE)|android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
 input.setTextColor(Style.accent);input.setTextSize(16);input.setGravity(Gravity.CENTER);
 input.setSelectAllOnFocus(true);input.setText(String.valueOf(value));
 input.setContentDescription(title+" in milliseconds, minimum 5");
 input.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Style.accent));
 cell(r,input,1.35f);cell(r,label("ms",13),.6f);
 input.addTextChangedListener(new android.text.TextWatcher(){
 public void beforeTextChanged(CharSequence s,int a,int b,int c){}
 public void onTextChanged(CharSequence s,int a,int b,int c){}
 public void afterTextChanged(android.text.Editable text){
 input.setTextColor(valid(input)?Style.accent:0xffff7278);
 }
 });
 input.setOnEditorActionListener((field,action,event)->{
 if(action!=android.view.inputmethod.EditorInfo.IME_ACTION_DONE&&action!=android.view.inputmethod.EditorInfo.IME_ACTION_NEXT&&(event==null||event.getKeyCode()!=KeyEvent.KEYCODE_ENTER))return false;
 if(event!=null&&event.getAction()!=KeyEvent.ACTION_DOWN)return true;
 if(!valid(input)||(!first&&!valid(delayField))){
 EditText bad=valid(input)?delayField:input;
 toast("Minimum 5 ms");bad.requestFocus();bad.selectAll();return true;
 }
 if(first)durationField.requestFocus();else toolbar();
 return true;
 });
 return input;
 }
 class Group {
 final int id;
 final TextView hold=new TextView(Tap.this);
 final java.util.ArrayList<View> targets=new java.util.ArrayList<>();
 final TapLoop loop;
 boolean down;
 Group(int index){
 id=index;
 loop=new TapLoop(cmd->send(cmd.equals("S\n")?"S "+id+"\n":cmd));
 hold.setBackground(Style.shape(Style.accent,dp(100)));
 hold.setTag("hold");hold.setContentDescription("Hold");
 }
 String countKey(){return id==0?"count":"count"+(id+1);}
 void addTarget(boolean restore){
 int i=targets.size();
 TextView target=label(""+(i+1),16);
 target.setTag((id==0?"":"g"+id+"_")+(i==0?"aim":"aim"+(i+1)));
 if(!restore)resetButton(target);
 paint(target,Style.card,Style.accent);
 targets.add(target);
 int col=(i+id)%3;
 add(target,48,68-24*col,40+34*(i/3));

 }
 void remove(){stop();loop.close();for(View t:targets)detach(t);detach(hold);}
 void stop(){if(down){down=false;loop.stop();}}
 void start(){
 if(down||targets.isEmpty())return;
 TapLoop.Target[] points=new TapLoop.Target[targets.size()];
 int rotation=wm.getDefaultDisplay().getRotation();
 int[] pos=new int[2];
 for(int i=0;i<points.length;i++){
 View v=targets.get(i);
 if(hitsPanel(v,pos)){toast("Move the panel away from the target");return;}
 
 int radius=Math.max(0,Math.min(v.getWidth(),v.getHeight())/2-Math.max(2,dp(2)));
 points[i]=new TapLoop.Target(id*6+i,radius,pos[0]+v.getWidth()/2.0,pos[1]+v.getHeight()/2.0,screen.x,screen.y,rotation,timingFor(v,"delay"),timingFor(v,"duration"));
 }
 down=true;loop.start(points);
 }
 }
 boolean isHold(View v){return v.getTag()!=null&&v.getTag().toString().startsWith("hold");}
 void counts(){
 prefs.putInt("holdCount",groups.size());
 for(Group g:groups)prefs.putInt(g.countKey(),g.targets.size());
 }
 void appendGroup(){
 Group g=new Group(0);groups.add(g);
 add(g.hold,diameter(g.hold),82,56);
 int count=Math.max(0,Math.min(6,prefs.getInt(g.countKey(),1)));
 for(int j=0;j<count;j++)g.addTarget(true);
 }
 void monitor(){
 int rotation=wm.getDefaultDisplay().getRotation();
 StringBuilder b=new StringBuilder("H "+generation+" "+screen.x+" "+screen.y+" "+rotation+" "+groups.size());
 for(Group g:groups){
 View hold=g.hold;
 int[] xy=new int[2];hold.getLocationOnScreen(xy);
 double cx=(xy[0]+hold.getWidth()/2.0)/screen.x,cy=(xy[1]+hold.getHeight()/2.0)/screen.y;
 double rx=hold.getWidth()*.5/screen.x,ry=hold.getHeight()*.5/screen.y;
 double u=cx,v=cy;
 switch(rotation){
 case 1:u=1-cy;v=cx;break;
 case 2:u=1-cx;v=1-cy;break;
 case 3:u=cy;v=1-cx;break;
 }
 if((rotation&1)!=0){double tmp=rx;rx=ry;ry=tmp;}
 b.append(" ").append(Math.round(u*100000)).append(" ").append(Math.round(v*100000)).append(" ").append(Math.round(rx*100000)).append(" ").append(Math.round(ry*100000));
 }
 send(b.append("\n").toString());
 }
 void resumeWhenLaidOut(int session){
 if(closed||!locked||session!=generation||groups.isEmpty())return;
 for(Group group:groups){
 if(group.hold.isLaidOut())continue;
 group.hold.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){
 public void onLayoutChange(View v,int l,int t,int r,int b,int ol,int ot,int or,int ob){
 v.removeOnLayoutChangeListener(this);
 h.post(()->resumeWhenLaidOut(session));
 }
 });
 return;
 }
 monitor();
 }
 void show(boolean keepLocked){
 if(closed)return;
 locked=keepLocked;wm.getDefaultDisplay().getRealSize(screen);
 panel=new LinearLayout(this);
 try{appendGroup();
 add(panel,panelWidth(),50,12);toolbar();
 if(locked)resumeWhenLaidOut(generation);}
 catch(Exception e){toast("Check the display over other apps permission");stopSelf();}
 }
 boolean blocked(){
 int[] pos=new int[2];
 for(Group g:groups){
 if(hitsPanel(g.hold,pos))return true;
 for(View v:g.targets)if(hitsPanel(v,pos))return true;
 }
 return false;
 }
  boolean hitsPanel(View v,int[] pos){
 int[] base=new int[2];v.getLocationOnScreen(pos);panel.getLocationOnScreen(base);
 int cx=pos[0]+v.getWidth()/2,cy=pos[1]+v.getHeight()/2;
 double dx=cx-Math.max(base[0],Math.min(cx,base[0]+editPanelWidth()));
 double dy=cy-Math.max(base[1],Math.min(cy,base[1]+dp(BAR_HEIGHT)));
 return dx*dx+dy*dy<=v.getWidth()*v.getWidth()/4.;
 }
 void lock(boolean l){
 stop();
 if(l&&blocked()){toast("Move Done away from holds and targets");return;}
 locked=l;generation++;toolbar();
 if(!l||groups.isEmpty())send("E\n");else monitor();
 }
 synchronized void send(String s){try{out.write(s.getBytes());out.flush();}catch(Exception e){stopSelf();}}
 void stop(){for(Group g:groups)g.stop();}
 void detach(View v){if(v!=null&&v.isAttachedToWindow())wm.removeViewImmediate(v);}
 void clear(){
 finishInput();
 stop();if(locked){generation++;locked=false;send("E\n");}
 for(Group g:groups)g.remove();groups.clear();detach(panel);
 }
 public void onConfigurationChanged(Configuration c){
 super.onConfigurationChanged(c);
 if(!ready||closed)return;
 boolean keepLocked=locked;
 clear();
 show(keepLocked);
 }
 public void onDestroy(){
 closed=true;h.removeCallbacksAndMessages(null);clear();unregisterReceiver(off);
 running=false;Main.refresh();
 try{if(out!=null)out.close();}catch(Exception ignored){}
 try{if(source!=null)source.close();}catch(Exception ignored){}
 if(args!=null)try{Shizuku.unbindUserService(args,link,true);}catch(Throwable ignored){}
 super.onDestroy();
 }
}
