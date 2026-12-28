#include <assert.h>
#include <stdarg.h>
#include <sys/ioctl.h>
#include <unistd.h>
#include <linux/input.h>
static int fakeIoctl(int,unsigned long,...);
static ssize_t fakeWrite(int,const void*,size_t);
#define ioctl fakeIoctl
#define write fakeWrite
#define main touchMain
#include "../src/tap.c"
#undef main
static int fakeIoctl(int f,unsigned long op,...){
 va_list ap;va_start(ap,op);int* buf=va_arg(ap,int*);va_end(ap);
 if(buf!=ids && op!=EVIOCGABS(ABS_MT_SLOT))buf[1]=500;
 return 0;
}
static ssize_t fakeWrite(int f,const void *data,size_t len){
 const struct input_event *ev=data;
 assert(len<=8*sizeof(*ev));
 assert(ev[0].code==ABS_MT_SLOT&&ev[0].value==n-1);
 if(ev[1].code==ABS_MT_TRACKING_ID)ids[n]=ev[1].value;
 return len;
}
int main(void){
 n=6;gen=1;t.maximum=65535;pressure=major=1;
 x.maximum=y.maximum=1000;
 hold=(Hold){50000,50000,5000,5000,0,0};
 for(int i=1;i<=n;i++)prior[i]=ids[i]=-1;
 ids[1]=42;monitor();assert(hold.owner==1);
 for(int i=0;i<128;i++){
 char msg[64];sprintf(msg,"D %d 50000 50000",i);command(msg);
 assert(active==i&&assigned==n&&ids[1]==42);
 sprintf(msg,"M %d 50001 50000",i);command(msg);
 sprintf(msg,"U %d",i);command(msg);
 assert(active==-1&&ids[n]==-1&&ids[1]==42);
 }
 command("D 0 20000 20000");ids[1]=-1;monitor();
 assert(!hold.owner&&active==-1&&ids[n]==-1);
 command("D 1 1000 1000");assert(active==-1);
}
