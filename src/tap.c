#include <linux/input.h>
#include <fcntl.h>
#include <sys/ioctl.h>
#include <unistd.h>
#include <stdio.h>
#include <poll.h>
#include <signal.h>
#include <stdlib.h>
#include <string.h>
#define AX(c,a) ioctl(fd,EVIOCGABS(c),&a)
int fd,n,pressure,major;
struct input_absinfo x,y,t,s,p,m;
int ids[34]={ABS_MT_TRACKING_ID};
int slots(void){return ioctl(fd,EVIOCGMTSLOTS((n+1)*sizeof(int)),ids);}
int valid(void){
 unsigned long prop=0;
 if(ioctl(fd,EVIOCGPROP(sizeof prop),&prop)<0||!(prop&(1ul<<INPUT_PROP_DIRECT)))return 0;
 if(AX(ABS_MT_SLOT,s)||AX(ABS_MT_POSITION_X,x)||AX(ABS_MT_POSITION_Y,y)||AX(ABS_MT_TRACKING_ID,t))return 0;
 n=s.maximum+1;
 if(n<3||n>32||s.minimum||x.maximum<=x.minimum||y.maximum<=y.minimum||t.maximum<32||slots()<0)return 0;
 pressure=!AX(ABS_MT_PRESSURE,p);major=!AX(ABS_MT_TOUCH_MAJOR,m);return 1;
}
int assigned,tag,active=-1;
int frame(int lift,int a,int b){
 if(AX(ABS_MT_SLOT,s))return 0;
 struct input_event e[8]={0};int j=0;
 #define ADD(T,C,V) e[j].type=T;e[j].code=C;e[j++].value=V
 int k=assigned-1,id=lift==1?-1:tag;
 if(lift&&ids[assigned]!=tag)return 1;
 ADD(EV_ABS,ABS_MT_SLOT,k);
 if(lift!=2){ADD(EV_ABS,ABS_MT_TRACKING_ID,id);}
 if(id>=0){
 ADD(EV_ABS,ABS_MT_POSITION_X,a);
 ADD(EV_ABS,ABS_MT_POSITION_Y,b);
 if(pressure){ADD(EV_ABS,ABS_MT_PRESSURE,p.maximum<45?p.maximum:45);}
 if(major){ADD(EV_ABS,ABS_MT_TOUCH_MAJOR,m.maximum<6?m.maximum:6);}
 }

 ADD(EV_ABS,ABS_MT_SLOT,s.value);
 ADD(EV_SYN,SYN_REPORT,0);
 size_t len=j*sizeof(*e);
 return write(fd,e,len)==(ssize_t)len;
}
typedef struct { int cx,cy,rx,ry,owner,tracking; } Hold;
Hold hold;
int gen,prior[33];
int getAxis(int axis,int *buf){
 buf[0]=axis;
 return ioctl(fd,EVIOCGMTSLOTS((n+1)*sizeof(int)),buf);
}
void drain(void){
 struct input_event buf[64];
 while(read(fd,buf,sizeof buf)==sizeof buf){}
}
int inside(Hold h,int a,int b){
 double dx=((a-x.minimum)*100000.0/(x.maximum-x.minimum)-h.cx)/h.rx;
 double dy=((b-y.minimum)*100000.0/(y.maximum-y.minimum)-h.cy)/h.ry;
 return dx*dx+dy*dy<=1;
}
unsigned serial;
int ours(int slot){return assigned==slot&&ids[slot]==tag;}
void releaseAll(void){
 if(!assigned||slots()<0)return;
 if(ours(assigned)&&!frame(1,0,0)&&!frame(1,0,0))return;
 assigned=0;active=-1;
}
void command(char *line){
 int i,u,v;
 int fields=sscanf(line+1,"%d %d %d",&i,&u,&v);
 if(fields<1||i<0||i>=6)return;
 if(line[0]=='U'){if(i==active)releaseAll();return;}
 if(!gen||!hold.owner||fields!=3||u<0||u>100000||v<0||v>100000)return;
 if(slots()<0||ids[hold.owner]!=hold.tracking)return;
 int moving=line[0]=='M';
 if(!moving&&line[0]!='D')return;
 if(assigned&&!ours(assigned)){assigned=0;active=-1;}
 if(moving&&active!=i)return;
 if(!moving){
 if(assigned)return;
 int slot=n;
 while(slot>0&&ids[slot]>=0)slot--;
 if(!slot)return;
 int id=-1;
 for(int tries=0;tries<32&&id<0;tries++){
 id=t.maximum-(serial++%32);
 for(int k=1;k<=n;k++)if(ids[k]==id)id=-1;
 }
 if(id<0)return;
 assigned=slot;tag=id;active=i;
 }
 int px=x.minimum+((long long)u*(x.maximum-x.minimum)+50000)/100000;
 int py=y.minimum+((long long)v*(y.maximum-y.minimum)+50000)/100000;
 frame(moving?2:0,px,py);
}

int monitor(void){
 if(slots()<0)return -1;
 if(hold.owner&&ids[hold.owner]!=hold.tracking){
 hold.owner=0;releaseAll();printf("UP %d\n",gen);
 }
 if(!hold.owner){
 int xx[34],yy[34],loaded=0;
 for(int i=1;i<=n;i++){
 if(ids[i]<0||ids[i]==prior[i]||ours(i))continue;
 if(!loaded){
 if(getAxis(ABS_MT_POSITION_X,xx)<0||getAxis(ABS_MT_POSITION_Y,yy)<0)return -1;
 loaded=1;
 }
 if(!inside(hold,xx[i],yy[i]))continue;
 hold.owner=i;hold.tracking=ids[i];printf("DOWN %d\n",gen);break;
 }
 }
 memcpy(prior,ids,(n+1)*sizeof(int));return 0;
}
int main(){
 setbuf(stdout,NULL);setbuf(stdin,NULL);
 for(int i=0;i<128;i++){
 char path[64];sprintf(path,"/dev/input/event%d",i);
 fd=open(path,O_RDWR|O_NONBLOCK);
 if(fd<0)continue;
 if(valid())break;
 close(fd);fd=-1;
 }
 if(fd<0){puts("NO");return 1;}
 puts("READY");
 char line[256];signal(SIGPIPE,SIG_IGN);atexit(releaseAll);
 for(;;){
 struct pollfd fds[2]={{0,POLLIN,0},{fd,POLLIN,0}};
 if(poll(fds,gen?2:1,-1)<0)return 6;
 if(gen&&fds[1].revents){
 if(fds[1].revents&(POLLHUP|POLLERR|POLLNVAL))return 6;
 drain();
 if(monitor()<0)return 6;
 }
 if(!fds[0].revents)continue;
 if(!fgets(line,sizeof line,stdin))break;
 if(line[0]=='S'){releaseAll();continue;}
 if(line[0]=='E'){releaseAll();gen=0;hold.owner=0;continue;}
 if(line[0]=='H'){
 releaseAll();hold.owner=0;
 if(sscanf(line+1,"%d %*d %*d %*d %d %d %d %d",&gen,&hold.cx,&hold.cy,&hold.rx,&hold.ry)!=5||hold.rx<=0||hold.ry<=0)return 7;
 drain();if(slots()<0)return 6;
 memcpy(prior,ids,(n+1)*sizeof(int));continue;
 }
 command(line);
 }
 return 0;
}
