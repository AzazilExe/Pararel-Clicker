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
int keys[6],tags[6],xs[6],ys[6];
int frame(int count,int lift){
 if(AX(ABS_MT_SLOT,s))return 0;
 struct input_event e[40]={0};int j=0;
 #define ADD(T,C,V) e[j].type=T;e[j].code=C;e[j++].value=V
 for(int i=0;i<count;i++){
 int k=keys[i],id=lift==1?-1:tags[i],a=xs[i],b=ys[i];
 if(lift&&ids[k+1]!=tags[i])continue;
 ADD(EV_ABS,ABS_MT_SLOT,k);
 if(lift!=2){ADD(EV_ABS,ABS_MT_TRACKING_ID,id);}
 if(id>=0){
 ADD(EV_ABS,ABS_MT_POSITION_X,a);
 ADD(EV_ABS,ABS_MT_POSITION_Y,b);
 if(pressure){ADD(EV_ABS,ABS_MT_PRESSURE,p.maximum<45?p.maximum:45);}
 if(major){ADD(EV_ABS,ABS_MT_TOUCH_MAJOR,m.maximum<6?m.maximum:6);}
 }
 }
 if(!j)return 1;
 ADD(EV_ABS,ABS_MT_SLOT,s.value);
 ADD(EV_SYN,SYN_REPORT,0);
 size_t len=j*sizeof(*e);
 return write(fd,e,len)==(ssize_t)len;
}
typedef struct { int cx,cy,rx,ry,owner,tracking; } Hold;
Hold holds[6];
int gen,nh,prior[33];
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
int assigned[36],tag[36];
unsigned serial;
int ours(int slot){
 for(int i=0;i<36;i++)if(assigned[i]==slot&&ids[slot]==tag[i])return 1;
 return 0;
}
void liftOne(int i){
 int k=assigned[i];
 if(!k)return;
 if(ids[k]==tag[i]){
 keys[0]=k-1;tags[0]=tag[i];
 if(!frame(1,1)&&!frame(1,1))return;
 }
 assigned[i]=0;
}
void releaseAll(void){
 if(slots()<0)return;
 for(int i=0;i<36;i++)liftOne(i);
}
void releaseGroup(int g){
 if(g<0||g>=6||slots()<0)return;
 for(int i=g*6;i<g*6+6;i++)liftOne(i);
}
void command(char *line){
 int i,u,v;
 int fields=sscanf(line+1,"%d %d %d",&i,&u,&v);
 if(fields<1||i<0||i>=36||slots()<0)return;
 if(line[0]=='U'){liftOne(i);return;}
 Hold h=holds[i/6];
 if(!gen||i/6>=nh||!h.owner||ids[h.owner]!=h.tracking||fields!=3||u<0||u>100000||v<0||v>100000)return;
 int moving=line[0]=='M';
 if(!moving&&line[0]!='D')return;
 if(assigned[i]&&ids[assigned[i]]!=tag[i])assigned[i]=0;
 if(moving&&!assigned[i])return;
 if(!moving){
 if(assigned[i])return;
 int slot=n;
 while(slot>0&&ids[slot]>=0)slot--;
 if(!slot)return;
 int id=-1;
 for(int tries=0;tries<32&&id<0;tries++){
 id=t.maximum-(serial++%32);
 for(int k=1;k<=n;k++)if(ids[k]==id)id=-1;
 }
 if(id<0)return;
 assigned[i]=slot;tag[i]=id;
 }
 keys[0]=assigned[i]-1;tags[0]=tag[i];
 xs[0]=x.minimum+((long long)u*(x.maximum-x.minimum)+50000)/100000;
 ys[0]=y.minimum+((long long)v*(y.maximum-y.minimum)+50000)/100000;
 frame(1,moving?2:0);
}

int monitor(void){
 if(slots()<0)return -1;
 for(int g=0;g<nh;g++){
 Hold *h=&holds[g];
 if(h->owner&&ids[h->owner]!=h->tracking){
 h->owner=0;releaseGroup(g);printf("UP %d %d\n",gen,g);
 if(slots()<0)return -1;
 }
 }
 int xx[34],yy[34];
 for(int i=1;i<=n;i++){
 if(ids[i]<0||ids[i]==prior[i]||ours(i))continue;
 if(getAxis(ABS_MT_POSITION_X,xx)<0||getAxis(ABS_MT_POSITION_Y,yy)<0)return -1;
 for(int g=0;g<nh;g++){
 Hold *h=&holds[g];if(h->owner||!inside(*h,xx[i],yy[i]))continue;
 h->owner=i;h->tracking=ids[i];printf("DOWN %d %d\n",gen,g);break;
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
 if(line[0]=='S'){int group;if(sscanf(line+1,"%d",&group)==1)releaseGroup(group);continue;}
 if(line[0]=='E'){releaseAll();gen=0;nh=0;continue;}
 if(line[0]=='H'){
 releaseAll();int len=0;
 if(sscanf(line+1,"%d %*d %*d %*d %d%n",&gen,&nh,&len)!=2||nh<1||nh>6)return 7;
 char *cur=line+1+len;
 for(int g=0;g<nh;g++){
 Hold *h=&holds[g];h->owner=0;
 if(sscanf(cur,"%d %d %d %d%n",&h->cx,&h->cy,&h->rx,&h->ry,&len)!=4||h->rx<=0||h->ry<=0)return 7;
 cur+=len;
 }
 drain();if(slots()<0)return 6;
 memcpy(prior,ids,(n+1)*sizeof(int));continue;
 }
 command(line);
 }
 return 0;
}
