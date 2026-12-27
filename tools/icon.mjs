// Generate the two adaptive icon resources from one symmetric path.
// Run from project root with Node.js and ImageMagick 6.
import {writeFileSync} from 'node:fs';
import {execFileSync} from 'node:child_process';
const origin=54, R=21.5, r=5.4, stroke=2.8;
const polar=([x,y],radius,angle)=>[x+radius*Math.cos(angle*Math.PI/180), y+radius*Math.sin(angle*Math.PI/180)];
const center=[origin,origin],tip=polar(center,R,225),wing=polar(center,R,-15);
const point=p=>p.map(x=>x.toFixed(5)).join(',');
const mirror=([x,y])=>[y,x];
const a=polar(tip,r,165),b=mirror(a),c=polar(wing,r,-75),d=polar(wing,r,70);
const neck=polar(d,12,160);
const path='M'+point(a)+' A'+r+','+r+' 0 0 1 '+point(b)+' L'+point(c)+' A'+r+','+r+' 0 0 1 '+point(d)+' L'+point(neck)+' Q'+[59,59].join(',')+' '+point(mirror(neck))+' L'+point(mirror(d))+' A'+r+','+r+' 0 0 1 '+point(mirror(c))+' Z';
for(const p of [tip,wing,mirror(wing)]){
 const edge=36-Math.hypot(p[0]-origin,p[1]-origin)-r-stroke/2;
 console.log('Circular edge clearance',edge.toFixed(4));
 if(Math.abs(edge-7.7)>1e-6)throw Error('Clearance');
}
execFileSync("convert",["-size","2160x2160","xc:black","-fill","none","-stroke","white","-strokewidth",String(stroke),"-draw","scale 20,20 path \""+path+"\"","-resize","432x432","-strip","-quality","98","res/drawable-nodpi/cursor_fg.jpg"]);
writeFileSync('res/drawable/icon.xml',`<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/cursor_bg"/>
    <foreground android:drawable="@drawable/cursor_fg"/>
    <monochrome>
        <vector android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
            <path android:strokeColor="#FFFFFFFF" android:strokeWidth="${stroke}" android:strokeLineJoin="round"
                android:pathData="${path}"/>
        </vector>
    </monochrome>
</adaptive-icon>\n`);
