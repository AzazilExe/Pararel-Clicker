package id.hoyoslave.holdtap;
import android.app.*;
import android.os.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.animation.*;
import rikka.shizuku.Shizuku;
public class Main extends Activity {
 static final String TITLE="Pararel Clicker",LABEL="Use pararel clicker";
 static final int BG=0xff191920, BLUE=0xff435173, TRACK=0xffb9c9ef, ON_BLUE=0xffdce6ff, THUMB=0xff39496b;
 LinearLayout power; Indicator indicator; TextView label;
 boolean asking,wasOn;
 class Indicator extends View{
  final Path check=new Path();
  Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
  float amount;ValueAnimator anim;
  Indicator(){super(Main.this);}
  void set(boolean on,boolean animate){
   if(anim!=null)anim.cancel();
   float end=on?1:0;
   if(!animate){amount=end;invalidate();return;}
   anim=ValueAnimator.ofFloat(amount,end);anim.setDuration(260);
   anim.addUpdateListener(a->{amount=(float)a.getAnimatedValue();invalidate();});anim.start();
  }
  protected void onDraw(Canvas c){
   c.save();c.scale(getWidth()/52f,getHeight()/32f);
   pen.setStyle(Paint.Style.FILL);pen.setColor(wasOn?TRACK:Style.card);
   c.drawRoundRect(0,0,52,32,16,16,pen);
   if(!wasOn){pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(2);pen.setColor(Style.off);c.drawRoundRect(1,1,51,31,15,15,pen);}
   float x=16+20*amount;
   pen.setStyle(Paint.Style.FILL);pen.setColor(wasOn?THUMB:Style.off);c.drawCircle(x,16,12,pen);
   pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(1.4f);pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeJoin(Paint.Join.ROUND);
   pen.setColor(wasOn?TRACK:Style.card);
   if(wasOn){check.rewind();check.moveTo(x-5,16);check.lineTo(x-1.5f,19.5f);check.lineTo(x+5,13);c.drawPath(check,pen);}
   else{c.drawLine(x-3,13,x+3,19,pen);c.drawLine(x-3,19,x+3,13,pen);}
   c.restore();
  }
 }
 public void onBackPressed(){moveTaskToBack(true);}
 void home(){
  ScrollView scroll=new ScrollView(this);
  scroll.setFitsSystemWindows(true);scroll.setBackgroundColor(BG);scroll.setFillViewport(true);
  scroll.setVerticalScrollBarEnabled(false);setContentView(scroll);
  LinearLayout root=new LinearLayout(this);
  root.setOrientation(LinearLayout.VERTICAL);root.setGravity(Gravity.CENTER);
  root.setPadding(dp(16),dp(24),dp(16),dp(24));scroll.addView(root,-1,-2);
  TextView title=new TextView(this);title.setText(TITLE);title.setTextColor(Style.text);
  title.setTextSize(36);title.setTypeface(Typeface.create("sans-serif-medium",0));
  title.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);title.setPadding(dp(8),0,0,0);title.setIncludeFontPadding(false);
  root.addView(title,-1,-2);
  LinearLayout.LayoutParams row=new LinearLayout.LayoutParams(-1,-2);
  row.topMargin=dp(32);
  power=cappedRow();
  addControls(root,row);
 }
 LinearLayout cappedRow(){
  return new LinearLayout(this){
   protected void onMeasure(int w,int h){
    int capped=Math.min(MeasureSpec.getSize(w),dp(480));
    super.onMeasure(MeasureSpec.makeMeasureSpec(capped,MeasureSpec.EXACTLY),h);
   }
  };
 }
 void addControls(LinearLayout root,LinearLayout.LayoutParams row){
  power.setGravity(Gravity.CENTER_VERTICAL);power.setMinimumHeight(dp(72));
  power.setPadding(dp(32),dp(12),dp(20),dp(12));
  label=new TextView(this);label.setText(LABEL);label.setTextSize(16);
  label.setTypeface(Typeface.create("sans-serif-medium",0));label.setPadding(0,0,dp(8),0);
  power.addView(label,new LinearLayout.LayoutParams(0,-2,1));
  indicator=new Indicator();power.addView(indicator,dp(52),dp(32));
  root.addView(power,row);power.setFocusable(true);power.setContentDescription(LABEL);
  power.setAccessibilityDelegate(new View.AccessibilityDelegate(){
   public void onInitializeAccessibilityNodeInfo(View v,android.view.accessibility.AccessibilityNodeInfo info){super.onInitializeAccessibilityNodeInfo(v,info);info.setClassName("android.widget.Switch");info.setCheckable(true);info.setChecked(Tap.running);}
  });
 }
 int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
 static Main visible;
 static void refresh(){if(visible!=null)visible.render();}
 final Shizuku.OnRequestPermissionResultListener result=(code,grant)->{
 if(code!=82||!asking)return;asking=false;
 if(grant==0)launch(true);else {Toast.makeText(this,"Shizuku permission denied",Toast.LENGTH_SHORT).show();render();}
 };
 public void onCreate(Bundle b){
 super.onCreate(b);Shizuku.addRequestPermissionResultListener(result);
 getWindow().setNavigationBarColor(BG);getWindow().setStatusBarColor(BG);
 home();
 power.setOnClickListener(v->{
 if(Tap.running){stopService(new Intent(this,Tap.class));return;}

 if(asking)return;
 begin();
 });render();
 }
 void begin(){
 try{
 if(Shizuku.pingBinder()){
 if(Shizuku.checkSelfPermission()==0){launch(true);return;}
 asking=true;Shizuku.requestPermission(82);return;
 }
 }catch(Throwable ignored){asking=false;}
 launch(false);
 }
 void launch(boolean shizuku){
 startForegroundService(new Intent(this,Tap.class).putExtra("shizuku",shizuku));
 }
 void render(){
 boolean on=Tap.running;
 boolean changed=wasOn!=on;if(!changed&&power.getBackground()!=null)return;wasOn=on;
 power.setActivated(on);label.setTextColor(on?ON_BLUE:Style.text);
 power.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(Style.line),Style.shape(on?BLUE:Style.card,dp(64)),null));
 indicator.set(on,changed&&power.isLaidOut());
 }
 protected void onResume(){super.onResume();visible=this;render();}
 protected void onPause(){if(visible==this)visible=null;super.onPause();}
 protected void onDestroy(){Shizuku.removeRequestPermissionResultListener(result);super.onDestroy();}
}
