package fr.elotoha.caldera;

import static java.lang.Math.*;

/** Positions in local XYZ, +Z towards the player. Built once per GL context. */
final class BattleMesh extends Triangles {
    static final int CORE=36, VERTEBRA=37, SHIELD=38, PINCER=39, DISH=40,
        FIGHTER=41, GUNSHIP=42, STARFISH=43, SCREEN=44;
    static final int STEEL=0x465573, BLACK=0x0d1523, COPPER=0xe58439, RED=0xff2914;
    BattleMesh() {
        super(SCREEN+1);
        for(int i=0;i<start.length;i++) {
            start[i]=size/STRIDE;
            if(i<CORE) rock(i/9,i%9);
            else switch(i) {
                case CORE: reactor();break;
                case VERTEBRA: vertebra();break;
                case SHIELD: shield();break;
                case PINCER: claw();break;
                case DISH: emitter();break;
                case FIGHTER: case GUNSHIP: fighter(i==GUNSHIP);break;
                case STARFISH: star();break;
                case SCREEN: quad(v(-1,-1,0),v(1,-1,0),v(1,1,0),v(-1,1,0));break;
            }
            count[i]=size/STRIDE-start[i];
        }
    }

    // Subdivide each octant of an octahedron. Shared edges sample the same field.
    float[] stone(int type,int oct,int i,int j,int n) {
        double x=i,y=j,z=n-i-j;
        double l=sqrt(x*x+y*y+z*z);
        x/=l;y/=l;z/=l;
        if((oct&1)>0) x=-x;
        if((oct&2)>0) y=-y;
        if((oct&4)>0) z=-z;
        double r;
        if(type==3) {
            // Truncated octahedron.
            r=.84/max(max(abs(x),max(abs(y),abs(z))),.65*(abs(x)+abs(y)+abs(z)));
        } else {
            double a=type*3.1;
            double f=sin(5*x+3*y+a)*cos(3*z-2*x)+.47*sin(11*y+3*z)*cos(9*z+a)+.21*cos(24*x+17*z)*sin(20*y);
            r=.835+.104*f+.064*sin(4*y-4*z+a)+.02*sin(71*x+83*y+89*z);
            if(type==1) r+=.12*abs(cos(7*x)*sin(9*z));
            if(type==2) r*=1.08-.32*exp(-11*((x-.28)*(x-.28)+(z-.82)*(z-.82)+y*y));
        }
        if(type==3) return v(r*x,r*y,r*z);
        return v(r*x*(type==1?.86:1.04),r*y*(type==2?.82:.94),r*z*.94);
    }
    void rock(int type,int piece) {
        int n=type==3?6:type==1?13:18;
        for(int o=0;o<8;o++) {
            if(piece!=0 && o!=piece-1) continue;
            paint(0xffffff,2);
            for(int i=0;i<n;i++) for(int j=0;j<n-i;j++) {
                float[] a=stone(type,o,i,j,n), b=stone(type,o,i+1,j,n), c=stone(type,o,i,j+1,n);
                tri(a,b,c);
                if(i+j+1<n) tri(c,b,stone(type,o,i+1,j+1,n));
            }
            if(piece==0) continue;
            paint(0xbab4ac,2);
            float[] origin=v(0,0,0);
            for(int i=0;i<n;i++) {
                tri(origin,stone(type,o,i,0,n),stone(type,o,i+1,0,n));
                tri(origin,stone(type,o,0,i,n),stone(type,o,0,i+1,n));
                tri(origin,stone(type,o,i,n-i,n),stone(type,o,i+1,n-i-1,n));
            }
        }
    }

    // Machined curved plates with bevels along their lit edges.
    void ring(int color,int mat,double inner,double outer,double z,double h,int count,double gap,double phase) {
        paint(color,mat);
        double b=min(.035,(outer-inner)*.27);
        for(int i=0;i<count;i++) {
            double a=phase+TAU*(i+gap*.5)/count,c=phase+TAU*(i+1-gap*.5)/count;
            quad(radial(a,inner,z),radial(c,inner,z),radial(c,inner+b,z+h),radial(a,inner+b,z+h));
            quad(radial(a,inner+b,z+h),radial(c,inner+b,z+h),radial(c,outer-b,z+h),radial(a,outer-b,z+h));
            quad(radial(a,outer-b,z+h),radial(c,outer-b,z+h),radial(c,outer,z),radial(a,outer,z));
            if(gap>0) for(double d:new double[]{a,c})
                quad(radial(d,inner,z),radial(d,outer,z),radial(d,outer-b,z+h),radial(d,inner+b,z+h));
        }
    }
    void disc(int color,int mat,double x,double y,double z,double r,double h,int n) {
        paint(color,mat);
        for(int i=0;i<n;i++) {
            double a=TAU*i/n,b=TAU*(i+1)/n;
            tri(v(x,y,z+h),v(x+r*cos(a),y+r*sin(a),z),v(x+r*cos(b),y+r*sin(b),z));
        }
    }
    void reactor() {
        disc(BLACK,0,0,0,-.18,.99,.32,48);
        ring(COPPER,0,.79,1,-.08,.22,12,.13,PI/12);
        ring(RED,1,.76,.82,.16,.03,48,.15,0);
        ring(STEEL,0,.43,.78,.13,.21,12,.055,PI/12);
        ring(STEEL,0,.52,.755,.35,.13,12,.24,PI/12);
        ring(BLACK,0,.57,.72,.44,.03,12,.44,PI/12);
        ring(0xff9a32,1,.60,.69,.48,.015,24,.52,0);
        ring(COPPER,0,.38,.515,.32,.14,36,.035,0);
        ring(BLACK,0,.25,.41,.38,.15,36,0,0);
        ring(RED,1,.29,.34,.54,.04,24,.25,0);
        disc(RED,1,0,0,.54,.264,.05,32);
        disc(0xffb03e,1,0,0,.60,.183,.02,32);
        disc(0xfffce3,1,0,0,.63,.115,.02,20);
        for(int i=0;i<6;i++) {
            double a=TAU*i/6,x=.86*cos(a),y=.86*sin(a);
            disc(BLACK,0,x,y,.26,.127,.09,10);
            disc(ALLOY,0,x,y,.36,.081,.05,8);
            disc(RED,1,x,y,.42,.04,.025,8);
        }
    }
    void vertebra() {
        paint(STEEL,0);
        quad(v(0,-.55,-.37),v(2.5,-.4,-.37),v(2.5,.4,-.37),v(0,.55,-.37));
        paint(COPPER,0);
        quad(v(0,-.12,-.33),v(2.5,-.12,-.33),v(2.5,.12,-.33),v(0,.12,-.33));
        disc(BLACK,0,0,0,-.2,1.08,.6,10);
        ring(COPPER,0,.54,.97,.04,.42,8,.06,0);
        ring(STEEL,0,.46,.88,.48,.21,8,.15,0);
        disc(BLACK,0,0,0,.56,.52,.18,12);
        disc(0xff731b,1,0,0,.78,.19,.05,10);
    }
    void shield() {
        disc(BLACK,0,0,0,0,.87,.32,16);
        ring(STEEL,0,.3,1,.06,.36,10,.06,0);
        ring(ICE,1,.8,1,.45,.04,20,.035,0);
        ring(STEEL,0,.37,.77,.45,.19,10,.14,0);
        disc(0x144488,0,0,0,.64,.41,.12,16);
        disc(ICE,1,0,0,.78,.25,.08,16);
        disc(0xffffff,1,0,0,.88,.14,.08,16);
    }
    void emitter() {
        ring(COPPER,0,.22,1,0,.24,10,.13,0);
        ring(STEEL,0,.32,.89,.24,.25,20,0,0);
        ring(0xad49ff,1,.48,.72,.52,.08,20,.08,0);
        disc(0xff94ff,1,0,0,.48,.36,.08,16);
    }
    void claw() {
        disc(BLACK,0,-.22,0,0,.67,.22,12);
        for(int s=-1;s<=1;s+=2) {
            float[] a=v(-.81,.18*s,0),b=v(.1,.98*s,.11),c=v(1.2,.43*s,.24);
            float[] d=v(.08,.38*s,.33),e=v(-.03,.72*s,.59);
            paint(COPPER,0);tri(a,b,e);tri(a,d,e);
            paint(PEARL,0);tri(e,b,c);
            paint(STEEL,0);tri(e,c,d);
            paint(RED,1);tri(d,c,v(.17,.22*s,.25));
        }
        disc(0xff6623,1,-.28,0,.42,.24,.12,10);
    }
    void star() {
        for(int i=0;i<6;i++) {
            double a=i*PI/3;
            float[] u=radial(a,.43,.12),q=radial(a-.32,1.08,.04),r=radial(a+.58,.38,.12);
            float[] v=radial(a+.06,.65,.31);
            paint(PEARL,0);tri(q,u,v);
            paint(STEEL,0);tri(q,r,v);
            paint(RED,1);tri(u,r,v);
        }
        ring(COPPER,0,.2,.49,.15,.23,12,.1,0);
        disc(RED,1,0,0,.41,.24,.06,12);
    }
    void pod(int color,int mat,double y,double z,double x,double r,double to,double end) {
        paint(color,mat);
        for(int i=0;i<12;i++) {
            double a=TAU*i/12,b=a+TAU/12;
            quad(v(x,y+r*cos(a),z+r*sin(a)),v(x,y+r*cos(b),z+r*sin(b)),
                v(to,y+end*cos(b),z+end*sin(b)),v(to,y+end*cos(a),z+end*sin(a)));
        }
    }

    void fighter(boolean guns) {
        for(int s=-1;s<=1;s+=2) {
            float[] nose=v(.84,.06*s,.05),wing=v(-.63,.93*s,0),rear=v(-.61,.12*s,.1);
            float[] ridge=v(-.18,.52*s,.16),back=v(-.60,.37*s,.1);
            paint(PEARL,0);tri(nose,wing,ridge);tri(ridge,rear,nose);
            paint(0xd73113,0);tri(wing,ridge,back);
            paint(ALLOY,0);tri(back,ridge,rear);
            paint(STEEL,0);tri(wing,ridge,v(-.63,.67*s,.14));
            pod(BLACK,0,.28*s,.13,-.71,.14,.53,.012);
            pod(PEARL,0,.28*s,.16,-.51,.13,.43,.042);
            pod(0xff4c11,0,.28*s,.16,-.59,.135,-.46,.138);
            pod(ALLOY,0,.28*s,.16,-.68,.14,-.6,.15);
            pod(ICE,1,.28*s,.16,-.76,.093,-.68,.108);
            if(guns) {
                pod(STEEL,0,.67*s,.1,-.56,.12,.34,.041);
                pod(PEARL,0,.67*s,.12,-.46,.097,.12,.085);
                pod(COPPER,0,.67*s,.12,.12,.085,.18,.07);
                pod(ICE,1,.67*s,.1,.31,.05,.41,.035);
            }
        }
        pod(STEEL,0,0,.15,-.66,.08,-.32,.22);
        pod(PEARL,0,0,.15,-.32,.22,1,.028);
        pod(0xc52012,0,0,.19,.65,.085,.99,.025);
        pod(0x102e5d,0,0,.308,-.28,.03,-.08,.145);
        pod(0x0b4375,0,0,.308,-.08,.145,.49,.01);
    }
}
