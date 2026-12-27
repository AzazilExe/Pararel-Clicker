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
  root.setFocusableInTouchMode(true);
  delayInput=timingCard(root,"Click delay","delay");
  durationInput=timingCard(root,"Press duration","duration");
 }
 static int defaultMs(Context context,String key){
  return context.getSharedPreferences("defaults",0).getInt(key,Variation.DEFAULT_MS);
 }
 EditText delayInput,durationInput;
 EditText timingCard(LinearLayout root,String title,String key){
  LinearLayout card=cappedRow();
  card.setOrientation(LinearLayout.VERTICAL);
  card.setBackground(Style.shape(Style.card,dp(24)));
  card.setPadding(dp(18),dp(14),dp(18),dp(6));
  LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
  params.topMargin=dp(10);root.addView(card,params);
  LinearLayout header=new LinearLayout(this);
  header.setGravity(Gravity.CENTER_VERTICAL);card.addView(header,-1,-2);
  TextView name=new TextView(this);
  name.setText(title);name.setTextSize(16);name.setTextColor(Style.text);
  name.setTypeface(Typeface.create("sans-serif-medium",0));
  header.addView(name,new LinearLayout.LayoutParams(0,-2,1));
  TextView offset=new TextView(this);offset.setText("±5 ms");offset.setTextSize(14);
  offset.setTextColor(Style.accent);header.addView(offset);
  LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);card.addView(row,-1,dp(56));
  EditText input=new EditText(this);
  boolean first="delay".equals(key);
  input.setSingleLine(true);input.setSelectAllOnFocus(true);
  input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
  input.setImeOptions((first?android.view.inputmethod.EditorInfo.IME_ACTION_NEXT:android.view.inputmethod.EditorInfo.IME_ACTION_DONE)|android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
  input.setTextSize(19);input.setTextColor(Style.text);
  input.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Style.accent));
  input.setContentDescription(title+" in milliseconds, minimum 5");
  input.setText(String.valueOf(defaultMs(this,key)));
  row.addView(input,new LinearLayout.LayoutParams(0,dp(52),1));
  TextView unit=new TextView(this);unit.setText("ms");unit.setTextColor(Style.text);unit.setPadding(dp(10),0,dp(4),0);
  row.addView(unit);
  input.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence s,int start,int count,int after){}
   public void onTextChanged(CharSequence s,int start,int before,int count){}
   public void afterTextChanged(android.text.Editable s){
    boolean valid=Variation.parseDelay(s.toString())>=5;
    offset.setText(valid?"±5 ms":"Minimum 5 ms");
    offset.setTextColor(valid?Style.accent:0xffff7278);
   }
  });
  input.setOnFocusChangeListener((v,focused)->{if(!focused)saveInput(input,key);});
  input.setOnEditorActionListener((v,action,event)->{
   if(action!=android.view.inputmethod.EditorInfo.IME_ACTION_NEXT&&action!=android.view.inputmethod.EditorInfo.IME_ACTION_DONE&&(event==null||event.getKeyCode()!=KeyEvent.KEYCODE_ENTER))return false;
   if(event!=null&&event.getAction()!=KeyEvent.ACTION_DOWN)return true;
   if(!saveInput(input,key)){input.selectAll();return true;}
   if(first)durationInput.requestFocus();
   else if(saveDefaults()){
    root.requestFocus();
    getSystemService(android.view.inputmethod.InputMethodManager.class).hideSoftInputFromWindow(v.getWindowToken(),0);
   }
   return true;
  });
  return input;
 }
 boolean saveInput(EditText input,String key){
  int ms=Variation.parseDelay(input.getText().toString());
  if(ms<5)return false;
  if(defaultMs(this,key)!=ms)getSharedPreferences("defaults",0).edit().putInt(key,ms).apply();
  return true;
 }
 boolean saveDefaults(){
  boolean delayOK=saveInput(delayInput,"delay"),durationOK=saveInput(durationInput,"duration");
  if(delayOK&&durationOK)return true;
  EditText invalid=delayOK?durationInput:delayInput;
  invalid.requestFocus();invalid.selectAll();return false;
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

 if(asking||!saveDefaults())return;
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
 protected void onPause(){saveInput(delayInput,"delay");saveInput(durationInput,"duration");if(visible==this)visible=null;super.onPause();}
 protected void onDestroy(){Shizuku.removeRequestPermissionResultListener(result);super.onDestroy();}
}
