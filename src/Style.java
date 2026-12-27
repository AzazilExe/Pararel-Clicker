package com.pararelclicker;
import android.content.res.ColorStateList;
import android.graphics.drawable.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.animation.*;
class Style {
 static final int bg=0xff1a1b20,card=0xff292c34,
 accent=0xffb8c6ee,onAccent=0xff3c3d61,text=0xffe4e5f0,
 muted=0x80e4e5f0,
 dangerBg=0xff7f3f3f,line=0x11ffffff,off=0xff73757f;
 static GradientDrawable shape(int fill,float r){
 GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(r);return d;
 }
 static float spring(float fraction){
 double t=fraction*.38,omega=Math.sqrt(800),decay=.6*omega,frequency=.8*omega;
 if(fraction>=1)return 1;
 return (float)(1-Math.exp(-decay*t)*(Math.cos(frequency*t)+.75*Math.sin(frequency*t)));
 }
 static void button(TextView v,boolean primary,int radius){
 boolean replace="Replace".contentEquals(v.getText());
 int fill=replace?dangerBg:primary?accent:card;
 v.setTextColor(primary&&!replace?onAccent:text);
 v.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
 v.setGravity(Gravity.CENTER);v.setIncludeFontPadding(false);
 GradientDrawable body=shape(fill,radius);
 v.setBackground(new RippleDrawable(ColorStateList.valueOf(line),body,null));
 int pressed=v.getResources().getDimensionPixelSize(R.dimen.m3_sys_shape_corner_value_small);
 v.setOnTouchListener((view,e)->{
 int action=e.getActionMasked();
 if(action==MotionEvent.ACTION_DOWN)body.setCornerRadius(pressed);
 else if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL)body.setCornerRadius(radius);
 return false;
 });
 StateListAnimator state=new StateListAnimator();
 for(int i:new int[]{1,0}){
 float scale=i==1?.94f:1;
 ObjectAnimator a=ObjectAnimator.ofPropertyValuesHolder(v,PropertyValuesHolder.ofFloat("scaleX",scale),PropertyValuesHolder.ofFloat("scaleY",scale));
 a.setDuration(i==1?90:380);if(i==0)a.setInterpolator(Style::spring);
 state.addState(i==1?new int[]{android.R.attr.state_pressed}:new int[0],a);
 }
 v.setStateListAnimator(state);
 }
 static class Slider extends SeekBar {
 final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
 final float track,handle,bar,d;
 Slider(android.content.Context c){
 super(c);d=getResources().getDisplayMetrics().density;
 track=16*d;handle=44*d;bar=4*d;
 setThumb(null);setProgressDrawable(null);setBackground(null);setPadding(Math.round(8*d),0,Math.round(8*d),0);
 setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
 }
 final Path path=new Path();
 final float[] radii=new float[8];
 void segment(Canvas c,float l,float r,float y,boolean active){
 if(r<=l)return;
 float h=track/2,outer=Math.min(h,(r-l)/2),inner=Math.min(outer,2*d);
 for(int i=0;i<8;i++)radii[i]=(i<2||i>=6)==active?outer:inner;
 path.rewind();path.addRoundRect(l,y-h,r,y+h,radii,Path.Direction.CW);
 paint.setColor(active?accent:0xff353b4e);c.drawPath(path,paint);
 }
 protected synchronized void onDraw(Canvas c){
 float a=getPaddingLeft(),b=getWidth()-getPaddingRight(),cy=getHeight()/2f,x=a+(b-a)*getProgress()/Math.max(1f,getMax());
 float gap=6*d;
 segment(c,a-8*d,x-gap,cy,true);segment(c,x+gap,b+8*d,cy,false);
 int ticks=b-a<78*d?4:6;
 for(int i=0;i<=ticks;i++){
 float pos=a+(b-a)*i/ticks;
 if(Math.abs(pos-x)<gap+2*d)continue;
 paint.setColor(pos<x?onAccent:accent);c.drawCircle(pos,cy,2*d,paint);
 }
 paint.setColor(accent);
 float w=bar*(isPressed()?.25f:.5f);
 c.drawRoundRect(x-w,cy-handle/2,x+w,cy+handle/2,w,w,paint);
 }
 }
}
